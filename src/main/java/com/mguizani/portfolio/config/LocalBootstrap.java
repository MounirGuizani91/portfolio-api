package com.mguizani.portfolio.config;

import com.mguizani.portfolio.domain.Article;
import com.mguizani.portfolio.domain.ArticleDetail;
import com.mguizani.portfolio.domain.Mission;
import com.mguizani.portfolio.domain.Project;
import com.mguizani.portfolio.service.PortfolioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.util.List;

/**
 * En local uniquement : crée la table dans DynamoDB Local (même structure que
 * Terraform) et insère des exemples, pour développer sans AWS.
 */
@Component
@Profile("local")
public class LocalBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalBootstrap.class);

    private final DynamoDbClient dynamo;
    private final AppProperties props;
    private final PortfolioService portfolio;

    public LocalBootstrap(DynamoDbClient dynamo, AppProperties props, PortfolioService portfolio) {
        this.dynamo = dynamo;
        this.props = props;
        this.portfolio = portfolio;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            dynamo.describeTable(b -> b.tableName(props.tableName()));
            log.info("Table {} déjà présente", props.tableName());
            return;
        } catch (ResourceNotFoundException e) {
            createTable();
        }
        seed();
    }

    private void createTable() {
        ProvisionedThroughput capacity = ProvisionedThroughput.builder()
                .readCapacityUnits(5L).writeCapacityUnits(5L).build();
        dynamo.createTable(b -> b
                .tableName(props.tableName())
                .attributeDefinitions(
                        attr("PK"), attr("SK"), attr("GSI1PK"), attr("GSI1SK"))
                .keySchema(key("PK", KeyType.HASH), key("SK", KeyType.RANGE))
                .provisionedThroughput(capacity)
                .globalSecondaryIndexes(GlobalSecondaryIndex.builder()
                        .indexName("GSI1")
                        .keySchema(key("GSI1PK", KeyType.HASH), key("GSI1SK", KeyType.RANGE))
                        .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
                        .provisionedThroughput(capacity)
                        .build()));
        try (var waiter = dynamo.waiter()) {
            waiter.waitUntilTableExists(b -> b.tableName(props.tableName()));
        }
        log.info("Table {} créée dans DynamoDB Local", props.tableName());
    }

    private void seed() {
        portfolio.saveMission(new Mission(
                "client-1-migration-kubernetes", "[Client n° 1]", "[Secteur]", "[Lead dev full-stack]",
                "2024-03", null,
                "[Le problème du client et ce que tu as livré, en deux phrases.]",
                "[Le contexte à ton arrivée.]",
                List.of("[Action 1]", "[Action 2]", "[Action 3]"),
                List.of(new Mission.Result("[-X %]", "[temps de déploiement]")),
                List.of("java", "spring-boot", "kubernetes", "aws", "terragrunt"),
                List.of("terragrunt-dev-prod"), List.of("portfolio-serverless"), true));

        portfolio.saveMission(new Mission(
                "client-2-plateforme-angular", "[Client n° 2]", "[Secteur]", "[Dev Java / Angular]",
                "2022-01", "2024-02",
                "[Le problème du client et ce que tu as livré, en deux phrases.]",
                "[Le contexte à ton arrivée.]",
                List.of("[Action 1]", "[Action 2]"),
                List.of(),
                List.of("java", "angular", "mongodb"),
                List.of(), List.of(), true));

        portfolio.saveProject(new Project(
                "portfolio-serverless", "Un portfolio serverless à quelques euros par mois",
                "Angular prérendu sur S3 + CloudFront, Spring Boot natif sur Lambda, DynamoDB, infra Terragrunt.",
                "Le code et l'architecture de ce site.",
                List.of("angular", "java", "aws", "terragrunt", "dynamodb"),
                "https://github.com/OWNER/portfolio-infra", null, List.of(),
                List.of("client-1-migration-kubernetes"), "2026-11", true));

        portfolio.saveArticle(new ArticleDetail(
                new Article("terragrunt-dev-prod", "Terragrunt : structurer ses environnements dev et prod",
                        "Un seul jeu de modules, des variables par environnement, et plus jamais de copier-coller.",
                        List.of("terragrunt", "aws"), 6, "2026-11-20", "client-1-migration-kubernetes", true),
                """
                # Terragrunt : structurer ses environnements dev et prod

                Avec Terraform seul, on finit vite par copier le même code dans un dossier
                dev et un dossier prod. Terragrunt règle ça.

                ## La structure du repo

                ```
                infra/
                ├── root.hcl
                ├── modules/
                └── live/
                    ├── dev/
                    └── prod/
                ```

                [La suite de ton article…]
                """));
        log.info("Données d'exemple insérées");
    }

    private static AttributeDefinition attr(String name) {
        return AttributeDefinition.builder().attributeName(name).attributeType(ScalarAttributeType.S).build();
    }

    private static KeySchemaElement key(String name, KeyType type) {
        return KeySchemaElement.builder().attributeName(name).keyType(type).build();
    }
}
