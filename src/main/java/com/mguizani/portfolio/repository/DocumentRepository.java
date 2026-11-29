package com.mguizani.portfolio.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mguizani.portfolio.config.AppProperties;
import com.mguizani.portfolio.domain.Slugs;
import com.mguizani.portfolio.domain.TagRef;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Accès DynamoDB pour les missions, projets et articles (single-table design).
 *
 * <pre>
 * Document : PK = MISSION#slug   SK = META
 *            GSI1PK = MISSION (publié) ou MISSION#DRAFT   GSI1SK = date#slug
 *            data = le document en JSON, tags = liste des technos
 * Tag      : PK = TAG#kubernetes SK = MISSION#slug   type, slug, title
 * </pre>
 *
 * Le document complet est stocké en JSON dans l'attribut "data" ; les clés et
 * les index portent ce qui sert aux requêtes. Les éléments "tag" permettent les
 * filtres par techno sans scan de la table.
 */
@Repository
public class DocumentRepository {

    static final String META = "META";

    private final DynamoDbClient dynamo;
    private final ObjectMapper json;
    private final String table;

    public DocumentRepository(DynamoDbClient dynamo, ObjectMapper json, AppProperties props) {
        this.dynamo = dynamo;
        this.json = json;
        this.table = props.tableName();
    }

    /** Ce qu'il faut savoir d'un document pour l'indexer. */
    public record Indexing(String slug, String sortKey, String title, List<String> tags, boolean published) {
    }

    public <T> void save(DocType type, Indexing idx, T document) {
        Set<String> newTags = normalize(idx.tags());
        Set<String> oldTags = findItem(type.pk(idx.slug()))
                .filter(DocumentRepository::isPublished)
                .map(DocumentRepository::tagsOf)
                .orElse(Set.of());

        List<TransactWriteItem> writes = new ArrayList<>();

        Map<String, AttributeValue> item = new HashMap<>();
        item.put("PK", s(type.pk(idx.slug())));
        item.put("SK", s(META));
        item.put("GSI1PK", s(idx.published() ? type.publishedIndexKey() : type.draftIndexKey()));
        item.put("GSI1SK", s(idx.sortKey() + "#" + idx.slug()));
        item.put("type", s(type.name()));
        item.put("data", s(toJson(document)));
        if (!newTags.isEmpty()) {
            item.put("tags", AttributeValue.fromL(newTags.stream().map(DocumentRepository::s).toList()));
        }
        writes.add(TransactWriteItem.builder().put(Put.builder().tableName(table).item(item).build()).build());

        Set<String> tagsToWrite = idx.published() ? newTags : Set.of();
        for (String tag : oldTags) {
            if (!tagsToWrite.contains(tag)) {
                writes.add(deleteTag(tag, type, idx.slug()));
            }
        }
        for (String tag : tagsToWrite) {
            Map<String, AttributeValue> tagItem = Map.of(
                    "PK", s("TAG#" + tag),
                    "SK", s(type.pk(idx.slug())),
                    "type", s(type.name()),
                    "slug", s(idx.slug()),
                    "title", s(idx.title()));
            writes.add(TransactWriteItem.builder().put(Put.builder().tableName(table).item(tagItem).build()).build());
        }

        dynamo.transactWriteItems(b -> b.transactItems(writes));
    }

    public <T> Optional<T> find(DocType type, String slug, Class<T> clazz) {
        return findItem(type.pk(slug)).map(item -> fromJson(item.get("data").s(), clazz));
    }

    /** Documents publiés, du plus récent au plus ancien. */
    public <T> List<T> listPublished(DocType type, Class<T> clazz) {
        return queryIndex(type.publishedIndexKey()).stream()
                .map(item -> fromJson(item.get("data").s(), clazz))
                .toList();
    }

    /** Publiés + brouillons (pour l'admin), du plus récent au plus ancien. */
    public <T> List<T> listAll(DocType type, Class<T> clazz) {
        List<Map<String, AttributeValue>> items = new ArrayList<>(queryIndex(type.publishedIndexKey()));
        items.addAll(queryIndex(type.draftIndexKey()));
        items.sort(Comparator.comparing((Map<String, AttributeValue> i) -> i.get("GSI1SK").s()).reversed());
        return items.stream().map(item -> fromJson(item.get("data").s(), clazz)).toList();
    }

    public boolean delete(DocType type, String slug) {
        Optional<Map<String, AttributeValue>> existing = findItem(type.pk(slug));
        if (existing.isEmpty()) {
            return false;
        }
        List<TransactWriteItem> writes = new ArrayList<>();
        writes.add(TransactWriteItem.builder()
                .delete(Delete.builder().tableName(table).key(key(type.pk(slug), META)).build())
                .build());
        tagsOf(existing.get()).forEach(tag -> writes.add(deleteTag(tag, type, slug)));
        dynamo.transactWriteItems(b -> b.transactItems(writes));
        return true;
    }

    /** Tout ce qui est publié pour une techno donnée. */
    public List<TagRef> findByTag(String tag) {
        String normalized = Slugs.normalizeTag(tag);
        List<TagRef> refs = new ArrayList<>();
        Map<String, AttributeValue> startKey = null;
        do {
            QueryResponse page = dynamo.query(QueryRequest.builder()
                    .tableName(table)
                    .keyConditionExpression("PK = :pk")
                    .expressionAttributeValues(Map.of(":pk", s("TAG#" + normalized)))
                    .exclusiveStartKey(startKey)
                    .build());
            page.items().forEach(i -> refs.add(new TagRef(i.get("type").s(), i.get("slug").s(), i.get("title").s())));
            startKey = page.hasLastEvaluatedKey() ? page.lastEvaluatedKey() : null;
        } while (startKey != null);
        return refs;
    }

    // --- outils ---------------------------------------------------------------

    private Optional<Map<String, AttributeValue>> findItem(String pk) {
        var response = dynamo.getItem(b -> b.tableName(table).key(key(pk, META)));
        return response.hasItem() && !response.item().isEmpty() ? Optional.of(response.item()) : Optional.empty();
    }

    private List<Map<String, AttributeValue>> queryIndex(String gsi1pk) {
        List<Map<String, AttributeValue>> items = new ArrayList<>();
        Map<String, AttributeValue> startKey = null;
        do {
            QueryResponse page = dynamo.query(QueryRequest.builder()
                    .tableName(table)
                    .indexName("GSI1")
                    .keyConditionExpression("GSI1PK = :pk")
                    .expressionAttributeValues(Map.of(":pk", s(gsi1pk)))
                    .scanIndexForward(false)
                    .exclusiveStartKey(startKey)
                    .build());
            items.addAll(page.items());
            startKey = page.hasLastEvaluatedKey() ? page.lastEvaluatedKey() : null;
        } while (startKey != null);
        return items;
    }

    private TransactWriteItem deleteTag(String tag, DocType type, String slug) {
        return TransactWriteItem.builder()
                .delete(Delete.builder().tableName(table).key(key("TAG#" + tag, type.pk(slug))).build())
                .build();
    }

    private static boolean isPublished(Map<String, AttributeValue> item) {
        AttributeValue gsi = item.get("GSI1PK");
        return gsi != null && !gsi.s().endsWith("#DRAFT");
    }

    private static Set<String> tagsOf(Map<String, AttributeValue> item) {
        AttributeValue tags = item.get("tags");
        if (tags == null || !tags.hasL()) {
            return Set.of();
        }
        Set<String> result = new LinkedHashSet<>();
        tags.l().forEach(v -> result.add(v.s()));
        return result;
    }

    private static Set<String> normalize(List<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        if (tags != null) {
            tags.stream().filter(Objects::nonNull).map(Slugs::normalizeTag).filter(t -> !t.isEmpty())
                    .forEach(result::add);
        }
        return result;
    }

    static Map<String, AttributeValue> key(String pk, String sk) {
        return Map.of("PK", s(pk), "SK", s(sk));
    }

    static AttributeValue s(String value) {
        return AttributeValue.fromS(value);
    }

    private String toJson(Object document) {
        try {
            return json.writeValueAsString(document);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation impossible", e);
        }
    }

    private <T> T fromJson(String value, Class<T> clazz) {
        try {
            return json.readValue(value, clazz);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Document illisible", e);
        }
    }
}
