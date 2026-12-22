package com.example.rskitchen5.Service;

import com.example.rskitchen5.Model.PasswordResetToken;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Model.User;
import com.example.rskitchen5.Repository.PasswordResetTokenRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Repository.UserRep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class PasswordManagementService {

    private static final Logger log = LoggerFactory.getLogger(PasswordManagementService.class);
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int RESET_EXPIRATION_MINUTES = 30;

    private final SecureRandom secureRandom = new SecureRandom();

    @Autowired
    private RestaurantRep restaurantRep;

    @Autowired
    private UserRep userRep;

    @Autowired
    private PasswordResetTokenRep tokenRep;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Transactional
    public void cambiarPassword(String email, String passwordActual, String nuevaPassword) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("No se pudo identificar el usuario actual.");
        }
        if (passwordActual == null || passwordActual.isBlank()) {
            throw new IllegalArgumentException("Debes ingresar tu contraseña actual.");
        }
        validarLongitudPassword(nuevaPassword);

        String correo = email.trim().toLowerCase();

        Optional<Restaurant> restOpt = restaurantRep.findByCorreo(correo);
        if (restOpt.isPresent()) {
            Restaurant r = restOpt.get();
            if (!passwordEncoder.matches(passwordActual, r.getContraseña())) {
                throw new IllegalArgumentException("La contraseña actual es incorrecta.");
            }
            r.setContraseña(passwordEncoder.encode(nuevaPassword));
            restaurantRep.save(r);
            return;
        }

        Optional<User> userOpt = userRep.findByMail(correo);
        if (userOpt.isPresent()) {
            User u = userOpt.get();
            if (!passwordEncoder.matches(passwordActual, u.getPassword())) {
                throw new IllegalArgumentException("La contraseña actual es incorrecta.");
            }
            u.setPassword(passwordEncoder.encode(nuevaPassword));
            userRep.save(u);
            return;
        }

        throw new IllegalArgumentException("No se encontró la cuenta asociada al correo actual.");
    }

    @Transactional
    public Optional<String> solicitarRecuperacion(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        String correo = email.trim().toLowerCase();
        boolean existe = restaurantRep.findByCorreo(correo).isPresent()
                || userRep.findByMail(correo).isPresent();
        if (!existe) {
            // No revelar si la cuenta existe o no
            log.info("Solicitud de recuperación recibida para correo no registrado");
            return Optional.empty();
        }

        // Invalidar tokens previos sin usar para este correo
        List<PasswordResetToken> previos = tokenRep.findByEmailAndUsadoFalse(correo);
        for (PasswordResetToken t : previos) {
            t.setUsado(true);
        }
        if (!previos.isEmpty()) {
            tokenRep.saveAll(previos);
        }

        String token = generarTokenSeguro();
        LocalDateTime expiraEn = LocalDateTime.now().plusMinutes(RESET_EXPIRATION_MINUTES);
        tokenRep.save(new PasswordResetToken(token, correo, expiraEn));

        log.info("Enlace de recuperación generado para {} -> /restablecer-password?token={}", correo, token);
        return Optional.of(token);
    }

    public boolean esTokenValido(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        return tokenRep.findByToken(token.trim())
                .filter(t -> !t.isUsado() && !t.isExpirado())
                .isPresent();
    }

    @Transactional
    public void restablecerPassword(String token, String nuevaPassword) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token de recuperación inválido.");
        }
        validarLongitudPassword(nuevaPassword);

        PasswordResetToken resetToken = tokenRep.findByToken(token.trim())
                .orElseThrow(() -> new IllegalArgumentException("El enlace de recuperación no es válido o ya fue utilizado."));

        if (resetToken.isUsado()) {
            throw new IllegalArgumentException("Este enlace de recuperación ya fue utilizado.");
        }
        if (resetToken.isExpirado()) {
            throw new IllegalArgumentException("El enlace de recuperación ha expirado. Solicita uno nuevo.");
        }

        String correo = resetToken.getEmail();
        String hash = passwordEncoder.encode(nuevaPassword);

        boolean actualizado = false;
        Optional<Restaurant> restOpt = restaurantRep.findByCorreo(correo);
        if (restOpt.isPresent()) {
            Restaurant r = restOpt.get();
            r.setContraseña(hash);
            restaurantRep.save(r);
            actualizado = true;
        } else {
            Optional<User> userOpt = userRep.findByMail(correo);
            if (userOpt.isPresent()) {
                User u = userOpt.get();
                u.setPassword(hash);
                userRep.save(u);
                actualizado = true;
            }
        }

        if (!actualizado) {
            throw new IllegalArgumentException("No se encontró la cuenta asociada a este enlace.");
        }

        resetToken.setUsado(true);
        tokenRep.save(resetToken);
    }

    private void validarLongitudPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("La nueva contraseña debe tener al menos " + MIN_PASSWORD_LENGTH + " caracteres.");
        }
    }

    private String generarTokenSeguro() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
