package com.mguizani.portfolio.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Une vue de page envoyée par le site (caractères d'URL courants, sans espace ni requête). */
public record ViewRequest(@NotBlank @Size(max = 200) @Pattern(regexp = "^/[A-Za-z0-9/._~%\\-]*$") String path) {
}
