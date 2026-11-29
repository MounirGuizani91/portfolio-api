package com.mguizani.portfolio.web;

import com.mguizani.portfolio.domain.Article;
import com.mguizani.portfolio.domain.ArticleDetail;
import com.mguizani.portfolio.domain.ContactMessage;
import com.mguizani.portfolio.domain.Mission;
import com.mguizani.portfolio.domain.Project;
import com.mguizani.portfolio.service.ContactService;
import com.mguizani.portfolio.service.PortfolioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * API d'administration (back-office). Protégée par {@link AdminKeyFilter} :
 * header X-Admin-Key obligatoire.
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final PortfolioService portfolio;
    private final ContactService contact;

    public AdminController(PortfolioService portfolio, ContactService contact) {
        this.portfolio = portfolio;
        this.contact = contact;
    }

    // --- Missions ---------------------------------------------------------------

    @GetMapping("/missions")
    List<Mission> missions() {
        return portfolio.allMissions();
    }

    @GetMapping("/missions/{slug}")
    Mission mission(@PathVariable String slug) {
        return portfolio.mission(slug, true).orElseThrow(() -> new NotFoundException("Mission"));
    }

    @PutMapping("/missions/{slug}")
    ResponseEntity<Mission> saveMission(@PathVariable String slug, @Valid @RequestBody Mission mission) {
        requireSameSlug(slug, mission.slug());
        portfolio.saveMission(mission);
        return ResponseEntity.ok(mission);
    }

    @DeleteMapping("/missions/{slug}")
    ResponseEntity<Void> deleteMission(@PathVariable String slug) {
        return portfolio.deleteMission(slug) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // --- Projets ----------------------------------------------------------------

    @GetMapping("/projects")
    List<Project> projects() {
        return portfolio.allProjects();
    }

    @GetMapping("/projects/{slug}")
    Project project(@PathVariable String slug) {
        return portfolio.project(slug, true).orElseThrow(() -> new NotFoundException("Projet"));
    }

    @PutMapping("/projects/{slug}")
    ResponseEntity<Project> saveProject(@PathVariable String slug, @Valid @RequestBody Project project) {
        requireSameSlug(slug, project.slug());
        portfolio.saveProject(project);
        return ResponseEntity.ok(project);
    }

    @DeleteMapping("/projects/{slug}")
    ResponseEntity<Void> deleteProject(@PathVariable String slug) {
        return portfolio.deleteProject(slug) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // --- Articles ---------------------------------------------------------------

    @GetMapping("/articles")
    List<Article> articles() {
        return portfolio.allArticles();
    }

    @GetMapping("/articles/{slug}")
    ArticleDetail article(@PathVariable String slug) {
        return portfolio.article(slug, true).orElseThrow(() -> new NotFoundException("Article"));
    }

    @PutMapping("/articles/{slug}")
    ResponseEntity<ArticleDetail> saveArticle(@PathVariable String slug, @Valid @RequestBody ArticleDetail detail) {
        requireSameSlug(slug, detail.article().slug());
        portfolio.saveArticle(detail);
        return ResponseEntity.ok(detail);
    }

    @DeleteMapping("/articles/{slug}")
    ResponseEntity<Void> deleteArticle(@PathVariable String slug) {
        return portfolio.deleteArticle(slug) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // --- Messages ---------------------------------------------------------------

    @GetMapping("/messages")
    List<ContactMessage> messages(@RequestParam(defaultValue = "NEW") ContactMessage.Status status) {
        return contact.byStatus(status);
    }

    @PatchMapping("/messages/{id}")
    ResponseEntity<Void> changeStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        ContactMessage.Status status = ContactMessage.Status.valueOf(body.getOrDefault("status", "READ"));
        return contact.changeStatus(id, status) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    private static void requireSameSlug(String path, String body) {
        if (!path.equals(body)) {
            throw new IllegalArgumentException("Le slug de l'URL et celui du document diffèrent");
        }
    }
}
