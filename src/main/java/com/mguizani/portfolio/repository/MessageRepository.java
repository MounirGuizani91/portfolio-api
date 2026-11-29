package com.mguizani.portfolio.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mguizani.portfolio.config.AppProperties;
import com.mguizani.portfolio.domain.ContactMessage;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.mguizani.portfolio.repository.DocumentRepository.key;
import static com.mguizani.portfolio.repository.DocumentRepository.s;

/**
 * Messages de contact, statistiques de visites et quotas anti-spam.
 *
 * <pre>
 * Message : PK = MESSAGE#id          SK = META    GSI1PK = MESSAGE#NEW   GSI1SK = createdAt
 * Visites : PK = STATS#2026-11-28    SK = PAGE#/missions    views (compteur atomique)
 * Quota   : PK = QUOTA#2026-11-28    SK = CONTACT#ip-hachée count, ttl (suppression auto)
 * </pre>
 */
@Repository
public class MessageRepository {

    private final DynamoDbClient dynamo;
    private final ObjectMapper json;
    private final String table;

    public MessageRepository(DynamoDbClient dynamo, ObjectMapper json, AppProperties props) {
        this.dynamo = dynamo;
        this.json = json;
        this.table = props.tableName();
    }

    public void save(ContactMessage message) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("PK", s("MESSAGE#" + message.id()));
        item.put("SK", s(DocumentRepository.META));
        item.put("GSI1PK", s("MESSAGE#" + message.status().name()));
        item.put("GSI1SK", s(message.createdAt()));
        item.put("data", s(toJson(message)));
        dynamo.putItem(b -> b.tableName(table).item(item));
    }

    public Optional<ContactMessage> find(String id) {
        var response = dynamo.getItem(b -> b.tableName(table).key(key("MESSAGE#" + id, DocumentRepository.META)));
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(fromJson(response.item().get("data").s()));
    }

    /** Messages d'un statut, du plus récent au plus ancien. */
    public List<ContactMessage> findByStatus(ContactMessage.Status status) {
        List<ContactMessage> result = new ArrayList<>();
        Map<String, AttributeValue> startKey = null;
        do {
            QueryResponse page = dynamo.query(QueryRequest.builder()
                    .tableName(table)
                    .indexName("GSI1")
                    .keyConditionExpression("GSI1PK = :pk")
                    .expressionAttributeValues(Map.of(":pk", s("MESSAGE#" + status.name())))
                    .scanIndexForward(false)
                    .exclusiveStartKey(startKey)
                    .build());
            page.items().forEach(i -> result.add(fromJson(i.get("data").s())));
            startKey = page.hasLastEvaluatedKey() ? page.lastEvaluatedKey() : null;
        } while (startKey != null);
        return result;
    }

    /** Compte une vue de page (opération atomique, pas de lecture préalable). */
    public void incrementView(String path) {
        String day = LocalDate.now(ZoneOffset.UTC).toString();
        dynamo.updateItem(b -> b.tableName(table)
                .key(key("STATS#" + day, "PAGE#" + path))
                .updateExpression("ADD #v :one")
                .expressionAttributeNames(Map.of("#v", "views"))
                .expressionAttributeValues(Map.of(":one", AttributeValue.fromN("1"))));
    }

    /**
     * Incrémente un compteur journalier et renvoie sa nouvelle valeur.
     * Le TTL supprime le compteur automatiquement après 2 jours.
     */
    public long incrementDailyQuota(String scope, String subject) {
        String day = LocalDate.now(ZoneOffset.UTC).toString();
        long expiresAt = Instant.now().plus(2, ChronoUnit.DAYS).getEpochSecond();
        var response = dynamo.updateItem(b -> b.tableName(table)
                .key(key("QUOTA#" + day, scope + "#" + subject))
                .updateExpression("ADD #c :one SET #ttl = if_not_exists(#ttl, :ttl)")
                .expressionAttributeNames(Map.of("#c", "count", "#ttl", "ttl"))
                .expressionAttributeValues(Map.of(
                        ":one", AttributeValue.fromN("1"),
                        ":ttl", AttributeValue.fromN(Long.toString(expiresAt))))
                .returnValues(ReturnValue.UPDATED_NEW));
        return Long.parseLong(response.attributes().get("count").n());
    }

    private String toJson(ContactMessage message) {
        try {
            return json.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private ContactMessage fromJson(String value) {
        try {
            return json.readValue(value, ContactMessage.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
