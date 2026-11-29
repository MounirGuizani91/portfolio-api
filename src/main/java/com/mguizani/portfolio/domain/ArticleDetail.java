package com.mguizani.portfolio.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Un article complet : métadonnées + contenu Markdown. */
public record ArticleDetail(@Valid @NotNull Article article, @NotNull String content) {
}
