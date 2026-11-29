package com.mguizani.portfolio.content;

import java.util.Optional;

/** Stockage du contenu lourd (Markdown des articles) : S3 sur AWS, disque en local. */
public interface ContentStore {

    Optional<String> read(String key);

    void write(String key, String content);

    void delete(String key);

    static String articleKey(String slug) {
        return "articles/" + slug + ".md";
    }
}
