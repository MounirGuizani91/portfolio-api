package com.mguizani.portfolio.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS pour le développement local uniquement (site sur localhost:4200, API sur 8080).
 * Sur AWS, c'est API Gateway qui gère CORS : on ne le double pas ici.
 */
@Configuration
@Profile("local")
public class LocalCorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:4200")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("content-type", "x-admin-key");
    }
}
