package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Service.PasswordManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.Optional;

@Controller
public class CuentaController {

    @Autowired
    private PasswordManagementService passwordService;

    @Autowired
    private Environment environment;

    @GetMapping("/recuperar-password")
    public String vistaRecuperarPassword() {
        return "recuperar-password";
    }

    @PostMapping("/recuperar-password")
    public String procesarRecuperacion(@RequestParam("email") String email, RedirectAttributes redirect) {
        Optional<String> tokenOpt = passwordService.solicitarRecuperacion(email);
        redirect.addFlashAttribute("mensajeExito",
                "Si el correo existe en SR Kitchen, hemos generado un enlace de recuperación válido por 30 minutos.");
        if (esPerfilDev() && tokenOpt.isPresent()) {
            redirect.addFlashAttribute("devResetUrl", "/restablecer-password?token=" + tokenOpt.get());
        }
        return "redirect:/recuperar-password";
    }

    @GetMapping("/restablecer-password")
    public String vistaRestablecerPassword(@RequestParam(value = "token", required = false) String token, Model model) {
        boolean valido = passwordService.esTokenValido(token);
        model.addAttribute("token", token);
        model.addAttribute("tokenValido", valido);
        if (!valido) {
            model.addAttribute("mensajeError", "El enlace de recuperación no es válido o ha expirado.");
        }
        return "restablecer-password";
    }

    @PostMapping("/restablecer-password")
    public String procesarRestablecimiento(@RequestParam("token") String token,
                                           @RequestParam("nuevaPassword") String nuevaPassword,
                                           @RequestParam("confirmarPassword") String confirmarPassword,
                                           RedirectAttributes redirect) {
        if (!nuevaPassword.equals(confirmarPassword)) {
            redirect.addFlashAttribute("mensajeError", "Las contraseñas no coinciden.");
            return "redirect:/restablecer-password?token=" + token;
        }
        try {
            passwordService.restablecerPassword(token, nuevaPassword);
            return "redirect:/login?reset=true";
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/restablecer-password?token=" + token;
        }
    }

    @GetMapping("/cuenta/password")
    public String vistaCambiarPassword() {
        return "cambiar-password";
    }

    @PostMapping("/cuenta/password")
    public String procesarCambiarPassword(Authentication authentication,
                                            @RequestParam("passwordActual") String passwordActual,
                                            @RequestParam("nuevaPassword") String nuevaPassword,
                                            @RequestParam("confirmarPassword") String confirmarPassword,
                                            RedirectAttributes redirect) {
        if (authentication == null || authentication.getName() == null) {
            return "redirect:/login";
        }
        if (!nuevaPassword.equals(confirmarPassword)) {
            redirect.addFlashAttribute("mensajeError", "La nueva contraseña y su confirmación no coinciden.");
            return "redirect:/cuenta/password";
        }
        try {
            passwordService.cambiarPassword(authentication.getName(), passwordActual, nuevaPassword);
            redirect.addFlashAttribute("mensajeExito", "Tu contraseña se ha actualizado correctamente.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/cuenta/password";
    }

    private boolean esPerfilDev() {
        return environment != null && Arrays.asList(environment.getActiveProfiles()).contains("dev");
    }
}
