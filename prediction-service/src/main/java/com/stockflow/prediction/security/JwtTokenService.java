package com.stockflow.prediction.security;

import com.stockflow.prediction.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

/** Verifies tokens issued by the auth service (same shared HMAC key). */
@Service
public class JwtTokenService {
    private final SecretKey signingKey;

    public JwtTokenService(JwtProperties properties) {
        if (properties.getSecret() == null || properties.getSecret().isBlank()) {
            throw new IllegalStateException("JWT secret is missing. Set JWT_SECRET to the same value the auth service uses.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(properties.getSecret());
        } catch (RuntimeException exception) {
            throw new IllegalStateException("JWT secret must be a Base64-encoded key of at least 32 bytes.", exception);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT secret must decode to at least 32 bytes.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /** Throws a JwtException if the signature is wrong, the token is expired or malformed. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
