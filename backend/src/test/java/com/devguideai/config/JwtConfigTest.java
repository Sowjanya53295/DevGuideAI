package com.devguideai.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;

class JwtConfigTest {

    private JwtConfig jwtConfig;

    private String validSecret;

    @BeforeEach
    void setUp() {

        jwtConfig = new JwtConfig();

        byte[] secretBytes = new byte[32];

        for (int index = 0; index < secretBytes.length; index++) {
            secretBytes[index] = (byte) (index + 1);
        }

        validSecret = Base64.getEncoder()
                .encodeToString(secretBytes);

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtSecret",
                validSecret
        );

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtIssuer",
                "devguide-ai"
        );
    }

    @Test
    void shouldCreateJwtSecretKeyFromValidBase64() {

        SecretKey secretKey = jwtConfig.jwtSecretKey();

        assertNotNull(secretKey);
        assertEquals("HmacSHA256", secretKey.getAlgorithm());
        assertEquals("RAW", secretKey.getFormat());
    }

    @Test
    void shouldRejectInvalidBase64Secret() {

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtSecret",
                "not-valid-base64!!!"
        );

        assertThrows(
                IllegalStateException.class,
                () -> jwtConfig.jwtSecretKey()
        );
    }

    @Test
    void shouldRejectSecretShorterThan32Bytes() {

        String shortSecret = Base64.getEncoder()
                .encodeToString(new byte[16]);

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtSecret",
                shortSecret
        );

        assertThrows(
                IllegalStateException.class,
                () -> jwtConfig.jwtSecretKey()
        );
    }

    @Test
    void shouldEncodeAndDecodeValidJwt() {

        SecretKey secretKey = jwtConfig.jwtSecretKey();

        JwtEncoder encoder = jwtConfig.jwtEncoder(secretKey);
        JwtDecoder decoder = jwtConfig.jwtDecoder(secretKey);

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(300);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("devguide-ai")
                .subject("test@example.com")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("userId", 42L)
                .claim("roles", java.util.List.of("CUSTOMER"))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        Jwt decodedJwt = decoder.decode(token);

        assertNotNull(decodedJwt);
        assertEquals("test@example.com", decodedJwt.getSubject());
        assertEquals("devguide-ai", decodedJwt.getClaimAsString("iss"));
        assertEquals(42L, ((Number) decodedJwt.getClaim("userId")).longValue());
    }

    @Test
    void shouldRejectExpiredJwt() {

        SecretKey secretKey = jwtConfig.jwtSecretKey();

        JwtEncoder encoder = jwtConfig.jwtEncoder(secretKey);
        JwtDecoder decoder = jwtConfig.jwtDecoder(secretKey);

        Instant issuedAt = Instant.now().minusSeconds(600);
        Instant expiresAt = Instant.now().minusSeconds(300);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("devguide-ai")
                .subject("test@example.com")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String expiredToken = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        assertThrows(
                JwtException.class,
                () -> decoder.decode(expiredToken)
        );
    }

    @Test
    void shouldRejectJwtWithWrongIssuer() {

        SecretKey secretKey = jwtConfig.jwtSecretKey();

        JwtEncoder encoder = jwtConfig.jwtEncoder(secretKey);
        JwtDecoder decoder = jwtConfig.jwtDecoder(secretKey);

        Instant issuedAt = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("wrong-issuer")
                .subject("test@example.com")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(300))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }
}