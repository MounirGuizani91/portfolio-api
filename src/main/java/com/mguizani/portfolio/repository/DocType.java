package com.mguizani.portfolio.repository;

/**
 * Types de documents stockés dans la table unique.
 * Le préfixe compose les clés : PK = "MISSION#banque-x", GSI1PK = "MISSION".
 */
public enum DocType {
    MISSION,
    PROJECT,
    ARTICLE;

    public String pk(String slug) {
        return name() + "#" + slug;
    }

    /** Index des documents publiés (visibles sur le site). */
    public String publishedIndexKey() {
        return name();
    }

    /** Index des brouillons (visibles seulement dans l'admin). */
    public String draftIndexKey() {
        return name() + "#DRAFT";
    }
}
