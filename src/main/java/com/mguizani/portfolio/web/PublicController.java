package com.mguizani.portfolio.web;

import com.mguizani.portfolio.domain.Article;
import com.mguizani.portfolio.domain.ArticleDetail;
import com.mguizani.portfolio.domain.Mission;
import com.mguizani.portfolio.domain.Project;
import com.mguizani.portfolio.domain.TagRef;
import com.mguizani.portfolio.service.PortfolioService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Lecture publique : utilisée par le site au moment du build, et par le « CV en API ». */
@RestController
public class PublicController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic();

    private final PortfolioService portfolio;

    public PublicController(PortfolioService portfolio) {
        this.portfolio = portfolio;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/missions")
    ResponseEntity<List<Mission>> missions() {
        return ResponseEntity.ok().cacheControl(CACHE).body(portfolio.publishedMissions());
    }

    @GetMapping("/missions/{slug}")
    ResponseEntity<Mission> mission(@PathVariable String slug) {
        return ResponseEntity.ok().cacheControl(CACHE)
                .body(portfolio.mission(slug, false).orElseThrow(() -> new NotFoundException("Mission")));
    }

    @GetMapping("/projects")
    ResponseEntity<List<Project>> projects() {
        return ResponseEntity.ok().cacheControl(CACHE).body(portfolio.publishedProjects());
    }

    @GetMapping("/projects/{slug}")
    ResponseEntity<Project> project(@PathVariable String slug) {
        return ResponseEntity.ok().cacheControl(CACHE)
                .body(portfolio.project(slug, false).orElseThrow(() -> new NotFoundException("Projet")));
    }

    @GetMapping("/articles")
    ResponseEntity<List<Article>> articles() {
        return ResponseEntity.ok().cacheControl(CACHE).body(portfolio.publishedArticles());
    }

    @GetMapping("/articles/{slug}")
    ResponseEntity<ArticleDetail> article(@PathVariable String slug) {
        return ResponseEntity.ok().cacheControl(CACHE)
                .body(portfolio.article(slug, false).orElseThrow(() -> new NotFoundException("Article")));
    }

    @GetMapping("/tags/{tag}")
    ResponseEntity<List<TagRef>> byTag(@PathVariable String tag) {
        return ResponseEntity.ok().cacheControl(CACHE).body(portfolio.byTag(tag));
    }

    /** Le « CV en API » : tout le parcours en un seul JSON. */
    @GetMapping("/cv")
    ResponseEntity<Map<String, Object>> cv() {
        return ResponseEntity.ok().cacheControl(CACHE).body(Map.of(
                "missions", portfolio.publishedMissions(),
                "projects", portfolio.publishedProjects(),
                "articles", portfolio.publishedArticles()));
    }
}
