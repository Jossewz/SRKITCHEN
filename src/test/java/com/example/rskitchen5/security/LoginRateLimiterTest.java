package com.example.rskitchen5.security;

import com.example.rskitchen5.Security.LoginRateLimiter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Seguridad - LoginRateLimiter y validación de login")
class LoginRateLimiterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("LoginRateLimiter bloquea tras alcanzar el máximo de fallos y se resetea con éxito")
    void testUnitRateLimiterBlockAndReset() {
        LoginRateLimiter limiter = new LoginRateLimiter(3, 15);
        String key = "127.0.0.1|user@test.com";

        assertFalse(limiter.isBlocked(key));
        limiter.recordFailure(key);
        limiter.recordFailure(key);
        assertFalse(limiter.isBlocked(key));
        limiter.recordFailure(key);
        assertTrue(limiter.isBlocked(key));

        limiter.reset(key);
        assertFalse(limiter.isBlocked(key));
    }

    @Test
    @DisplayName("POST /api/auth/login retorna 400 cuando correo o contraseña están vacíos")
    void testLoginValidationReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mail\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.details").exists());
    }

    @Test
    @DisplayName("POST /api/auth/login retorna 429 tras 10 intentos fallidos consecutivos")
    void testLoginRateLimitReturns429() throws Exception {
        String payload = "{\"mail\":\"ratelimit@test.com\",\"password\":\"wrong\"}";
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .header("X-Forwarded-For", "203.0.113.99")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", "203.0.113.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").exists());
    }
}
