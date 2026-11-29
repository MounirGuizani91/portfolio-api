package com.mguizani.portfolio.domain;

/** Un contenu lié à une techno : utilisé par les filtres (« tout ce qui parle de Kubernetes »). */
public record TagRef(String type, String slug, String title) {
}
