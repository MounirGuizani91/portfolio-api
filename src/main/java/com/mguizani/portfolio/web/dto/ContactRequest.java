package com.mguizani.portfolio.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Formulaire de contact.
 *
 * @param website champ piège (honeypot), caché dans le formulaire : doit rester vide
 */
public record ContactRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 200) String email,
        @Size(max = 200) String subject,
        @NotBlank @Size(min = 10, max = 5000) String message,
        String website
) {
}
