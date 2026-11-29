package com.mguizani.portfolio.content;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileContentStoreTest {

    @TempDir
    Path dir;

    @Test
    void ecritPuisRelit() {
        FileContentStore store = new FileContentStore(dir);
        store.write(ContentStore.articleKey("mon-article"), "# Titre");

        assertThat(store.read("articles/mon-article.md")).contains("# Titre");
        store.delete("articles/mon-article.md");
        assertThat(store.read("articles/mon-article.md")).isEmpty();
    }

    @Test
    void refuseDeSortirDuDossier() {
        FileContentStore store = new FileContentStore(dir);
        assertThatThrownBy(() -> store.read("../../etc/passwd"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
