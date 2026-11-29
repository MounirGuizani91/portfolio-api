package com.mguizani.portfolio.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.List;

/**
 * Un projet personnel.
 *
 * @param date   AAAA-MM, sert au tri
 * @param images clés S3 des images (bucket de contenu)
 */
public record Project(
        @NotBlank @Pattern(regexp = Slugs.PATTERN) String slug,
        @NotBlank String title,
        @NotBlank String summary,
        String content,
        List<String> stack,
        String repoUrl,
        String demoUrl,
        List<String> images,
        List<String> relatedMissions,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}") String date,
        boolean published
) {
}
