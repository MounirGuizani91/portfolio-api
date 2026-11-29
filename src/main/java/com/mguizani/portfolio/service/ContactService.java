package com.mguizani.portfolio.service;

import com.mguizani.portfolio.domain.ContactMessage;
import com.mguizani.portfolio.repository.MessageRepository;
import com.mguizani.portfolio.web.dto.ContactRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/** Réception des messages de contact, avec protections anti-spam. */
@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    /** Messages autorisés par adresse IP et par jour. */
    static final int MAX_PER_IP_PER_DAY = 5;

    private final MessageRepository messages;

    public ContactService(MessageRepository messages) {
        this.messages = messages;
    }

    public enum Outcome { ACCEPTED, IGNORED, RATE_LIMITED }

    public Outcome receive(ContactRequest request, String clientIp) {
        // Champ piège invisible pour un humain : s'il est rempli, c'est un robot.
        // On répond "OK" sans rien enregistrer, pour ne pas le renseigner.
        if (request.website() != null && !request.website().isBlank()) {
            log.info("Message ignoré (honeypot)");
            return Outcome.IGNORED;
        }
        long count = messages.incrementDailyQuota("CONTACT", hash(clientIp));
        if (count > MAX_PER_IP_PER_DAY) {
            return Outcome.RATE_LIMITED;
        }
        ContactMessage message = new ContactMessage(
                UUID.randomUUID().toString(),
                Instant.now().toString(),
                request.name().trim(),
                request.email().trim(),
                request.subject() == null ? "" : request.subject().trim(),
                request.message().trim(),
                ContactMessage.Status.NEW);
        messages.save(message);
        log.info("Nouveau message de contact {}", message.id());
        return Outcome.ACCEPTED;
    }

    public List<ContactMessage> byStatus(ContactMessage.Status status) {
        return messages.findByStatus(status);
    }

    public boolean changeStatus(String id, ContactMessage.Status status) {
        return messages.find(id)
                .map(m -> {
                    messages.save(m.withStatus(status));
                    return true;
                })
                .orElse(false);
    }

    /** On ne stocke jamais l'IP en clair (RGPD) : seulement une empreinte. */
    static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((value == null ? "unknown" : value).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
