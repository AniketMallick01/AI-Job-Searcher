package com.careerpulse.security;

import com.careerpulse.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private final AppProperties appProperties;
    private final SecretKey signingKey;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.signingKey = deriveKey(appProperties.getJwt().getSecret());
    }

    private SecretKey deriveKey(String rawSecret) {
        try {
            String effective = (rawSecret == null || rawSecret.isBlank())
                    ? "CareerPulseAI_Fallback_Key_Please_Set_JWT_SECRET_In_Env"
                    : rawSecret;
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(effective.getBytes(StandardCharsets.UTF_8));
            return Keys.hmacShaKeyFor(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Unable to initialize JWT signing key", ex);
        }
    }

    public String generateAccessToken(UserPrincipal principal) {
        return buildToken(principal, appProperties.getJwt().getExpirationMs(), "ACCESS");
    }

    public String generateRefreshToken(UserPrincipal principal) {
        return buildToken(principal, appProperties.getJwt().getRefreshExpirationMs(), "REFRESH");
    }

    private String buildToken(UserPrincipal principal, long ttlMs, String tokenType) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + ttlMs);
        return Jwts.builder()
                .subject(principal.getEmail())
                .claims(Map.of(
                        "uid", principal.getId(),
                        "role", principal.getRole().name(),
                        "type", tokenType
                ))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isValidAccessToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return "ACCESS".equals(claims.get("type", String.class))
                    && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isValidRefreshToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return "REFRESH".equals(claims.get("type", String.class))
                    && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }
}
