package com.japaneselearning.module_auth.util;

import com.japaneselearning.module_user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    @Value("${jwt.secret.access}")
    private String accessSecret;

    @Value("${jwt.secret.refresh}")
    private String refreshSecret;

    @Value("${jwt.expiration.access}")
    private long accessExpiration;

    @Value("${jwt.expiration.refresh}")
    private long refreshExpiration;

    @jakarta.annotation.PostConstruct
    public void validateSecrets() {
        validateSecret(accessSecret, "Access");
        validateSecret(refreshSecret, "Refresh");
    }

    private void validateSecret(String secret, String tokenType) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(tokenType + " token secret must be configured");
        }
        try {
            byte[] keyBytes = Decoders.BASE64.decode(secret.trim());
            if (keyBytes.length < 32) {
                throw new IllegalStateException(tokenType + " token secret must be at least 256 bits (32 bytes) when Base64-decoded");
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(tokenType + " token secret is not a valid Base64 string", e);
        }
    }

    // ================= Access Token Methods =================

    public String generateAccessToken(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("roles", user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toList()));
        claims.put("tokenVersion", user.getTokenVersion() != null ? user.getTokenVersion() : 1);
        return buildToken(claims, user.getEmail(), accessExpiration, getAccessSignInKey());
    }

    public boolean isAccessTokenValid(String token, String userEmail) {
        final String extractedEmail = extractAccessEmail(token);
        return (extractedEmail.equals(userEmail)) && !isAccessTokenExpired(token);
    }

    public String extractAccessEmail(String token) {
        return extractAccessClaim(token, Claims::getSubject);
    }

    public Long extractUserId(String token) {
        return extractAccessClaim(token, claims -> {
            Object id = claims.get("id");
            if (id instanceof Number) {
                return ((Number) id).longValue();
            }
            return null;
        });
    }

    public Integer extractTokenVersion(String token) {
        return extractAccessClaim(token, claims -> {
            Object ver = claims.get("tokenVersion");
            if (ver instanceof Number) {
                return ((Number) ver).intValue();
            }
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    public java.util.List<String> extractRoles(String token) {
        return extractAccessClaim(token, claims -> claims.get("roles", java.util.List.class));
    }

    private boolean isAccessTokenExpired(String token) {
        return extractAccessExpiration(token).before(new Date());
    }

    private Date extractAccessExpiration(String token) {
        return extractAccessClaim(token, Claims::getExpiration);
    }

    private <T> T extractAccessClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllAccessClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllAccessClaims(String token) {
        return Jwts.parser()
                .verifyWith(getAccessSignInKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getAccessSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(accessSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // ================= Refresh Token Methods =================

    public String generateRefreshToken(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("jti", UUID.randomUUID().toString());
        return buildToken(claims, user.getEmail(), refreshExpiration, getRefreshSignInKey());
    }

    public boolean isRefreshTokenValid(String token, String userEmail) {
        final String extractedEmail = extractRefreshEmail(token);
        return (extractedEmail.equals(userEmail)) && !isRefreshTokenExpired(token);
    }

    public String extractRefreshEmail(String token) {
        return extractRefreshClaim(token, Claims::getSubject);
    }

    private boolean isRefreshTokenExpired(String token) {
        return extractRefreshExpiration(token).before(new Date());
    }

    private Date extractRefreshExpiration(String token) {
        return extractRefreshClaim(token, Claims::getExpiration);
    }

    private <T> T extractRefreshClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllRefreshClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllRefreshClaims(String token) {
        return Jwts.parser()
                .verifyWith(getRefreshSignInKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getRefreshSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(refreshSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // ================= Common =================

    private String buildToken(Map<String, Object> extraClaims, String subject, long expiration, SecretKey key) {
        Map<String, Object> allClaims = new HashMap<>();
        if (extraClaims != null) {
            allClaims.putAll(extraClaims);
        }
        allClaims.putIfAbsent("jti", java.util.UUID.randomUUID().toString());

        return Jwts.builder()
                .claims(allClaims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }
}
