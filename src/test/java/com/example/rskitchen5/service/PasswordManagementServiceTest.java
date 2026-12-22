package com.example.rskitchen5.service;

import com.example.rskitchen5.Model.PasswordResetToken;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.PasswordResetTokenRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Repository.UserRep;
import com.example.rskitchen5.Service.PasswordManagementService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordManagementServiceTest {

    @Mock
    private RestaurantRep restaurantRep;

    @Mock
    private UserRep userRep;

    @Mock
    private PasswordResetTokenRep tokenRep;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private PasswordManagementService service;

    @Test
    @DisplayName("Debe cambiar la contraseña cuando la actual es válida")
    void testCambiarPassword_Success() {
        Restaurant r = new Restaurant(1L, "Demo", "admin@demo.com", "$hashActual");
        when(restaurantRep.findByCorreo("admin@demo.com")).thenReturn(Optional.of(r));
        when(passwordEncoder.matches("actual123", "$hashActual")).thenReturn(true);
        when(passwordEncoder.encode("nueva123")).thenReturn("$hashNuevo");

        service.cambiarPassword("admin@demo.com", "actual123", "nueva123");

        assertEquals("$hashNuevo", r.getContraseña());
        verify(restaurantRep).save(r);
    }

    @Test
    @DisplayName("Debe rechazar cambio de contraseña si la actual es incorrecta")
    void testCambiarPassword_WrongCurrent() {
        Restaurant r = new Restaurant(1L, "Demo", "admin@demo.com", "$hashActual");
        when(restaurantRep.findByCorreo("admin@demo.com")).thenReturn(Optional.of(r));
        when(passwordEncoder.matches("mala", "$hashActual")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.cambiarPassword("admin@demo.com", "mala", "nueva123"));
    }

    @Test
    @DisplayName("Debe generar token de recuperación y permitir restablecer contraseña")
    void testSolicitarYRestablecerPassword() {
        Restaurant r = new Restaurant(1L, "Demo", "admin@demo.com", "$old");
        when(restaurantRep.findByCorreo("admin@demo.com")).thenReturn(Optional.of(r));
        when(tokenRep.findByEmailAndUsadoFalse("admin@demo.com")).thenReturn(List.of());
        when(tokenRep.save(any(PasswordResetToken.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<String> tokenOpt = service.solicitarRecuperacion("admin@demo.com");
        assertTrue(tokenOpt.isPresent());

        PasswordResetToken stored = new PasswordResetToken(tokenOpt.get(), "admin@demo.com", LocalDateTime.now().plusMinutes(20));
        when(tokenRep.findByToken(tokenOpt.get())).thenReturn(Optional.of(stored));
        when(passwordEncoder.encode("reset123")).thenReturn("$resetHash");

        service.restablecerPassword(tokenOpt.get(), "reset123");

        assertEquals("$resetHash", r.getContraseña());
        assertTrue(stored.isUsado());
    }

    @Test
    @DisplayName("Debe no generar token si el correo no existe")
    void testSolicitarRecuperacion_UnknownEmail() {
        when(restaurantRep.findByCorreo("nadie@demo.com")).thenReturn(Optional.empty());
        when(userRep.findByMail("nadie@demo.com")).thenReturn(Optional.empty());

        Optional<String> tokenOpt = service.solicitarRecuperacion("nadie@demo.com");
        assertTrue(tokenOpt.isEmpty());
        verify(tokenRep, never()).save(any());
    }

    @Test
    @DisplayName("Debe rechazar token expirado")
    void testRestablecerPassword_ExpiredToken() {
        PasswordResetToken expired = new PasswordResetToken("tok-exp", "admin@demo.com", LocalDateTime.now().minusMinutes(5));
        when(tokenRep.findByToken("tok-exp")).thenReturn(Optional.of(expired));

        assertFalse(service.esTokenValido("tok-exp"));
        assertThrows(IllegalArgumentException.class, () -> service.restablecerPassword("tok-exp", "nueva123"));
    }
}
