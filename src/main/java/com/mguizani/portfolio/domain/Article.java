package com.mguizani.portfolio.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.List;

/**
 * Métadonnées d'un article. Le texte (Markdown) est stocké à part, dans S3,
 * pour garder les éléments DynamoDB légers (limite de 400 Ko par élément).
 *
 * @param publishedAt AAAA-MM-JJ, sert au tri
 */
public record Article(
        @NotBlank @Pattern(regexp = Slugs.PATTERN) String slug,
        @NotBlank String title,
        @NotBlank String excerpt,
        List<String> tags,
        int readingTime,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}") String publishedAt,
        String relatedMission,
        boolean published
) {
}
