package com.thropic.talki.scoring.contract;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

/** Tokens con la misma forma que emite identity-service: sub = email, claim userId. */
public final class TestTokens {

    public static final String SECRET = "test-secret-for-scoring-service-at-least-32-bytes";

    private static final Key KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    private TestTokens() {
    }

    public static String forUser(String userId) {
        return sign(userId, KEY, new Date(System.currentTimeMillis() + 3_600_000));
    }

    public static String expiredForUser(String userId) {
        return sign(userId, KEY, new Date(System.currentTimeMillis() - 60_000));
    }

    public static String signedWithOtherSecret(String userId) {
        Key other = Keys.hmacShaKeyFor("another-secret-that-identity-never-used-32b".getBytes(StandardCharsets.UTF_8));
        return sign(userId, other, new Date(System.currentTimeMillis() + 3_600_000));
    }

    public static HttpEntity<Void> bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
    }

    private static String sign(String userId, Key key, Date expiration) {
        return Jwts.builder()
                .setSubject(userId + "@talki.test")
                .claim("userId", userId)
                .setIssuedAt(new Date())
                .setExpiration(expiration)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }
}
