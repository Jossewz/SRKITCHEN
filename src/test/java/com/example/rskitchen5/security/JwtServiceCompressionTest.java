package com.example.rskitchen5.security;

import com.example.rskitchen5.Security.JwtService;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Seguridad - JwtService sin descompresión (CVE-2026-142242)")
class JwtServiceCompressionTest {

    private static final String SECRET = "rskitchen_super_secret_jwt_key_at_least_256_bits_length_123456789_abcdefg";

    private JwtService jwtService;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", SECRET);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 86_400_000L);
        signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Acepta JWS firmados normales")
    void acceptsNormalSignedToken() {
        String token = jwtService.generateToken("chef@rskitchen.com", "ADMIN", 1L, "Chef");
        assertEquals("chef@rskitchen.com", jwtService.extractEmail(token));
    }

    @Test
    @DisplayName("Rechaza tokens con header zip antes de descomprimir")
    void rejectsCompressedToken() {
        String compressedToken = Jwts.builder()
                .subject("atacante@test.com")
                .compressWith(Jwts.ZIP.DEF)
                .signWith(signingKey)
                .compact();

        assertThrows(JwtException.class, () -> jwtService.extractAllClaims(compressedToken));
    }
}
