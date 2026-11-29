package com.mguizani.portfolio.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.List;

/**
 * Une mission client.
 *
 * @param startDate au format AAAA-MM (sert aussi au tri)
 * @param endDate   AAAA-MM, ou null si la mission est en cours
 */
public record Mission(
        @NotBlank @Pattern(regexp = Slugs.PATTERN) String slug,
        @NotBlank String client,
        String sector,
        @NotBlank String role,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}") String startDate,
        String endDate,
        @NotBlank String summary,
        String context,
        List<String> actions,
        List<@Valid Result> results,
        List<String> stack,
        List<String> relatedArticles,
        List<String> relatedProjects,
        boolean published
) {
    /** Un résultat chiffré, ex. value = "-60 %", label = "temps de déploiement". */
    public record Result(@NotBlank String value, @NotBlank String label) {
    }
}
