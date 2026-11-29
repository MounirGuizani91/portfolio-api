package com.mguizani.portfolio.service;

import com.mguizani.portfolio.content.ContentStore;
import com.mguizani.portfolio.domain.Article;
import com.mguizani.portfolio.domain.ArticleDetail;
import com.mguizani.portfolio.domain.Mission;
import com.mguizani.portfolio.domain.Project;
import com.mguizani.portfolio.domain.TagRef;
import com.mguizani.portfolio.repository.DocType;
import com.mguizani.portfolio.repository.DocumentRepository;
import com.mguizani.portfolio.repository.DocumentRepository.Indexing;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/** Logique métier des missions, projets et articles. */
@Service
public class PortfolioService {

    private final DocumentRepository documents;
    private final ContentStore content;

    public PortfolioService(DocumentRepository documents, ContentStore content) {
        this.documents = documents;
        this.content = content;
    }

    // --- Missions ---------------------------------------------------------------

    public List<Mission> publishedMissions() {
        return documents.listPublished(DocType.MISSION, Mission.class);
    }

    public List<Mission> allMissions() {
        return documents.listAll(DocType.MISSION, Mission.class);
    }

    public Optional<Mission> mission(String slug, boolean includeDrafts) {
        return documents.find(DocType.MISSION, slug, Mission.class)
                .filter(m -> includeDrafts || m.published());
    }

    public void saveMission(Mission m) {
        documents.save(DocType.MISSION,
                new Indexing(m.slug(), m.startDate(), m.client() + " : " + m.role(), m.stack(), m.published()), m);
    }

    public boolean deleteMission(String slug) {
        return documents.delete(DocType.MISSION, slug);
    }

    // --- Projets ----------------------------------------------------------------

    public List<Project> publishedProjects() {
        return documents.listPublished(DocType.PROJECT, Project.class);
    }

    public List<Project> allProjects() {
        return documents.listAll(DocType.PROJECT, Project.class);
    }

    public Optional<Project> project(String slug, boolean includeDrafts) {
        return documents.find(DocType.PROJECT, slug, Project.class)
                .filter(p -> includeDrafts || p.published());
    }

    public void saveProject(Project p) {
        documents.save(DocType.PROJECT, new Indexing(p.slug(), p.date(), p.title(), p.stack(), p.published()), p);
    }

    public boolean deleteProject(String slug) {
        return documents.delete(DocType.PROJECT, slug);
    }

    // --- Articles ---------------------------------------------------------------

    public List<Article> publishedArticles() {
        return documents.listPublished(DocType.ARTICLE, Article.class);
    }

    public List<Article> allArticles() {
        return documents.listAll(DocType.ARTICLE, Article.class);
    }

    public Optional<ArticleDetail> article(String slug, boolean includeDrafts) {
        return documents.find(DocType.ARTICLE, slug, Article.class)
                .filter(a -> includeDrafts || a.published())
                .map(a -> new ArticleDetail(a, content.read(ContentStore.articleKey(slug)).orElse("")));
    }

    /**
     * Le texte va dans S3 d'abord : si DynamoDB échoue ensuite, un nouvel article reste
     * invisible (pas de métadonnées), un article existant garde ses anciennes métadonnées.
     */
    public void saveArticle(ArticleDetail detail) {
        Article a = detail.article();
        content.write(ContentStore.articleKey(a.slug()), detail.content());
        documents.save(DocType.ARTICLE, new Indexing(a.slug(), a.publishedAt(), a.title(), a.tags(), a.published()), a);
    }

    public boolean deleteArticle(String slug) {
        boolean deleted = documents.delete(DocType.ARTICLE, slug);
        if (deleted) {
            content.delete(ContentStore.articleKey(slug));
        }
        return deleted;
    }

    // --- Technos ----------------------------------------------------------------

    public List<TagRef> byTag(String tag) {
        return documents.findByTag(tag);
    }
}
