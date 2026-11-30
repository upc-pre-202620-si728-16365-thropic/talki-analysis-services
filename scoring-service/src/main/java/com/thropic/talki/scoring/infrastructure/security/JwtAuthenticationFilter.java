package com.thropic.talki.scoring.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thropic.talki.scoring.interfaces.rest.dto.ApiErrorResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;

/**
 * Valida el JWT emitido por identity-service (HS256 con el mismo JWT_SECRET) en las
 * consultas de reportes, igual que session-service desde SB1-02-B.
 *
 * <p>SB2-04: el usuario sale del claim {@code userId} del token. Un {@code userId}
 * enviado por el cliente ya no decide qué reporte se devuelve.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** Atributo de request con el id del usuario autenticado. */
    public static final String USER_ID_ATTRIBUTE = "talki.authenticatedUserId";

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final ObjectMapper objectMapper;
    private final Key signingKey;

    public JwtAuthenticationFilter(ObjectMapper objectMapper, @Value("${jwt.secret}") String secret) {
        this.objectMapper = objectMapper;
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Solo los reportes son datos de un estudiante; salud, actuator y OpenAPI siguen públicos. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/v1/reports");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            reject(response);
            return;
        }
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(header.substring("Bearer ".length()))
                    .getBody();
            Object userId = claims.get("userId");
            if (userId == null || userId.toString().isBlank()) {
                reject(response);
                return;
            }
            request.setAttribute(USER_ID_ATTRIBUTE, userId.toString());
            filterChain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("JWT rechazado para {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
            reject(response);
        }
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), new ApiErrorResponse(
                "UNAUTHENTICATED",
                "Se requiere un token válido",
                Instant.now().toString()));
    }
}
