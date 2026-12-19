package com.quanta.donglinyin.auth;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Date;

@Component
public class JwtService {
    private static final String ISSUER = "lab-equipment-system";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expires-in}")
    private long expiresIn;

    @PostConstruct
    void validateConfiguration() {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 characters");
        }
        if (expiresIn < 7200) {
            throw new IllegalStateException("JWT_EXPIRES_IN must be at least 7200 seconds");
        }
    }

    public String generate(UserEntity user) {
        Instant now = Instant.now();
        return JWT.create()
                .withIssuer(ISSUER)
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(now.plusSeconds(expiresIn)))
                .withClaim("userId", user.getId())
                .withClaim("username", user.getUsername())
                .withClaim("role", user.getRole().name())
                .sign(Algorithm.HMAC256(secret));
    }

    public CurrentUser verify(String token) {
        DecodedJWT jwt = JWT.require(Algorithm.HMAC256(secret)).withIssuer(ISSUER).build().verify(token);
        return new CurrentUser(
                jwt.getClaim("userId").asLong(),
                jwt.getClaim("username").asString(),
                Role.valueOf(jwt.getClaim("role").asString())
        );
    }

    public long getExpiresIn() {
        return expiresIn;
    }
}
