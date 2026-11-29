package com.mguizani.portfolio.config;

import com.mguizani.portfolio.content.ContentStore;
import com.mguizani.portfolio.content.FileContentStore;
import com.mguizani.portfolio.content.S3ContentStore;
import com.mguizani.portfolio.domain.Article;
import com.mguizani.portfolio.domain.ArticleDetail;
import com.mguizani.portfolio.domain.ContactMessage;
import com.mguizani.portfolio.domain.Mission;
import com.mguizani.portfolio.domain.Project;
import com.mguizani.portfolio.domain.TagRef;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;

import java.net.URI;
import java.nio.file.Path;

/**
 * Clients AWS. Le client HTTP UrlConnection démarre vite et fonctionne en natif.
 * Les identifiants et la région viennent de l'environnement (fournis par Lambda).
 */
@Configuration
// Les documents sont (dé)sérialisés en JSON par Jackson : on déclare les types
// pour la compilation native GraalVM.
@RegisterReflectionForBinding({Mission.class, Mission.Result.class, Project.class, Article.class,
        ArticleDetail.class, ContactMessage.class, TagRef.class})
public class AwsConfig {

    @Bean
    DynamoDbClient dynamoDbClient(AppProperties props) {
        DynamoDbClientBuilder builder = DynamoDbClient.builder()
                .httpClient(UrlConnectionHttpClient.create());
        if (StringUtils.hasText(props.dynamodbEndpoint())) {
            // DynamoDB Local : faux identifiants, région quelconque
            builder.endpointOverride(URI.create(props.dynamodbEndpoint()))
                    .region(Region.EU_WEST_3)
                    .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("local", "local")));
        }
        return builder.build();
    }

    @Bean
    ContentStore contentStore(AppProperties props) {
        if ("s3".equalsIgnoreCase(props.contentMode())) {
            S3Client s3 = S3Client.builder().httpClient(UrlConnectionHttpClient.create()).build();
            return new S3ContentStore(s3, props.contentBucket());
        }
        return new FileContentStore(Path.of(props.contentDir()));
    }

    /** Clé d'admin : lue une fois au démarrage, depuis SSM sur AWS, ou la config en local. */
    @Bean
    AdminKey adminKey(AppProperties props) {
        if (StringUtils.hasText(props.adminKeyParam())) {
            try (SsmClient ssm = SsmClient.builder().httpClient(UrlConnectionHttpClient.create()).build()) {
                String value = ssm.getParameter(GetParameterRequest.builder()
                                .name(props.adminKeyParam())
                                .withDecryption(true)
                                .build())
                        .parameter().value();
                return new AdminKey(value);
            }
        }
        return new AdminKey(props.adminKey());
    }

    public record AdminKey(String value) {
    }
}
