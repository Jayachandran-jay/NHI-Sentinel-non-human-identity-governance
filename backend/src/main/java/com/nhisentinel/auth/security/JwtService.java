package com.nhisentinel.auth.security;

import com.nhisentinel.common.security.TenantContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${nhi.security.jwt.secret}") String secret,
            @Value("${nhi.security.jwt.expiration-ms:86400000}") long expirationMs) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generateToken(TenantContext.PrincipalInfo principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(principal.userId().toString())
                .claim("email", principal.email())
                .claim("fullName", principal.fullName())
                .claim("organizationId", principal.organizationId().toString())
                .claim("organizationName", principal.organizationName())
                .claim("role", principal.role())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public TenantContext.PrincipalInfo parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new TenantContext.PrincipalInfo(
                UUID.fromString(claims.getSubject()),
                claims.get("email", String.class),
                claims.get("fullName", String.class),
                UUID.fromString(claims.get("organizationId", String.class)),
                claims.get("organizationName", String.class),
                claims.get("role", String.class)
        );
    }
}

