package com.mguizani.portfolio.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlugsTest {

    @Test
    void normaliseLesTags() {
        assertThat(Slugs.normalizeTag(" Spring Boot ")).isEqualTo("spring-boot");
        assertThat(Slugs.normalizeTag("Node.js")).isEqualTo("node-js");
        assertThat(Slugs.normalizeTag("Sécurité")).isEqualTo("securite");
    }

    @Test
    void distingueCCppEtCSharp() {
        assertThat(Slugs.normalizeTag("C")).isEqualTo("c");
        assertThat(Slugs.normalizeTag("C++")).isEqualTo("cplusplus");
        assertThat(Slugs.normalizeTag("C#")).isEqualTo("csharp");
    }
}
