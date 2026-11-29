package com.mguizani.portfolio.domain;

/**
 * Un message reçu via le formulaire de contact.
 *
 * @param createdAt horodatage ISO-8601 (UTC)
 */
public record ContactMessage(
        String id,
        String createdAt,
        String name,
        String email,
        String subject,
        String message,
        Status status
) {
    public enum Status { NEW, READ, ARCHIVED }

    public ContactMessage withStatus(Status newStatus) {
        return new ContactMessage(id, createdAt, name, email, subject, message, newStatus);
    }
}
