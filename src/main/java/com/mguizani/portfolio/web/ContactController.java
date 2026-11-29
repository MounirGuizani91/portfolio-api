package com.mguizani.portfolio.web;

import com.mguizani.portfolio.repository.MessageRepository;
import com.mguizani.portfolio.service.ContactService;
import com.mguizani.portfolio.web.dto.ContactRequest;
import com.mguizani.portfolio.web.dto.ViewRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Écritures publiques : formulaire de contact et compteur de visites. */
@RestController
public class ContactController {

    private final ContactService contact;
    private final MessageRepository stats;

    public ContactController(ContactService contact, MessageRepository stats) {
        this.contact = contact;
        this.stats = stats;
    }

    @PostMapping("/contact")
    ResponseEntity<?> contact(@Valid @RequestBody ContactRequest request, HttpServletRequest http) {
        return switch (contact.receive(request, clientIp(http))) {
            case ACCEPTED, IGNORED -> ResponseEntity.accepted().build();
            case RATE_LIMITED -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
                            "Trop de messages aujourd'hui, réessayez demain."));
        };
    }

    @PostMapping("/stats/view")
    ResponseEntity<Void> view(@Valid @RequestBody ViewRequest request) {
        stats.incrementView(request.path());
        return ResponseEntity.noContent().build();
    }

    /**
     * Derrière API Gateway, l'IP du visiteur est dans X-Forwarded-For. On prend la
     * DERNIÈRE valeur : c'est celle ajoutée par API Gateway. Les précédentes viennent
     * du client et peuvent être inventées (contournement du quota).
     */
    static String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String[] hops = forwarded.split(",");
            for (int i = hops.length - 1; i >= 0; i--) {
                if (!hops[i].isBlank()) {
                    return hops[i].trim();
                }
            }
        }
        return http.getRemoteAddr();
    }
}
