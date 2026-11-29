package com.mguizani.portfolio.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration de l'application (application.yml, ou variables d'environnement
 * APP_TABLE_NAME, APP_CONTENT_BUCKET, etc. sur Lambda).
 *
 * @param tableName        table DynamoDB
 * @param dynamodbEndpoint endpoint personnalisé (DynamoDB Local en dev), vide sur AWS
 * @param contentMode      "s3" sur AWS, "file" en local
 * @param contentBucket    bucket S3 du contenu (Markdown des articles)
 * @param contentDir       dossier local du contenu en mode "file"
 * @param adminKey         clé d'admin en clair (local uniquement)
 * @param adminKeyParam    nom du paramètre SSM qui contient la clé (AWS)
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String tableName,
        String dynamodbEndpoint,
        String contentMode,
        String contentBucket,
        String contentDir,
        String adminKey,
        String adminKeyParam
) {
}
