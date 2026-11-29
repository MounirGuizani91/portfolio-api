package com.mguizani.portfolio.domain;

import java.text.Normalizer;
import java.util.Locale;

/** Règles communes sur les identifiants lisibles (slugs) et les tags. */
public final class Slugs {

    /** minuscules, chiffres et tirets : "migration-kubernetes-banque-x" */
    public static final String PATTERN = "^[a-z0-9]+(?:-[a-z0-9]+)*$";

    private Slugs() {
    }

    /**
     * "Spring Boot" -> "spring-boot", "Sécurité" -> "securite", "C++" -> "cplusplus", "C#" -> "csharp".
     * Locale.ROOT : sinon "LINUX" donne "lınux" sur une JVM configurée en turc.
     * "+" et "#" sont traduits pour que C, C++ et C# ne tombent pas sur le même tag.
     */
    public static String normalizeTag(String tag) {
        String ascii = Normalizer.normalize(tag.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return ascii.replace("+", "plus").replace("#", "sharp")
                .replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
