package com.mguizani.portfolio.web;

import com.mguizani.portfolio.config.AwsConfig.AdminKey;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Protège /admin/** : le header X-Admin-Key doit correspondre à la clé stockée
 * dans SSM. Comparaison en temps constant (pas d'attaque par mesure du temps).
 */
@Component
public class AdminKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Admin-Key";

    private final byte[] expected;

    public AdminKeyFilter(AdminKey adminKey) {
        String value = adminKey.value();
        this.expected = value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * On teste le chemin DÉCODÉ et normalisé, comme le routage de Spring MVC :
     * avec getRequestURI() (brut), "/%61dmin/missions" échapperait au filtre
     * tout en atteignant AdminController.
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        return !(path.equals("/admin") || path.startsWith("/admin/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String provided = request.getHeader(HEADER);
        boolean ok = expected.length > 0
                && provided != null
                && MessageDigest.isEqual(expected, provided.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"status\":401,\"title\":\"Unauthorized\",\"detail\":\"Clé d'administration invalide\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
