package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.CierreCaja;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Security.UserPrincipal;
import com.example.rskitchen5.Service.CajaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/caja")
public class CajaController {

    @Autowired
    private CajaService cajaService;

    @Autowired
    private RestaurantRep restaurantRep;

    @GetMapping
    public String verCaja(Model model) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        Restaurant restaurant = (restaurantId != null) ? restaurantRep.findById(restaurantId).orElse(null) : null;
        Optional<CierreCaja> cajaAbiertaOpt = cajaService.obtenerCajaAbierta(restaurantId);

        if (cajaAbiertaOpt.isPresent()) {
            CierreCaja abierta = cajaAbiertaOpt.get();
            CajaService.ResumenCaja resumen = cajaService.calcularResumen(
                    restaurantId,
                    abierta.getFechaApertura(),
                    LocalDateTime.now()
            );
            BigDecimal efectivoEsperado = abierta.getMontoInicial().add(resumen.totalEfectivo());
            model.addAttribute("cajaAbierta", abierta);
            model.addAttribute("resumenActual", resumen);
            model.addAttribute("efectivoEsperadoActual", efectivoEsperado);
        } else {
            model.addAttribute("cajaAbierta", null);
        }

        List<CierreCaja> historial = cajaService.listarHistorial(restaurantId).stream()
                .filter(c -> "CERRADA".equalsIgnoreCase(c.getEstado()))
                .toList();

        model.addAttribute("historial", historial);
        model.addAttribute("restaurant", restaurant);
        return "caja";
    }

    @PostMapping("/abrir")
    public String abrirCaja(
            @RequestParam(defaultValue = "0") BigDecimal montoInicial,
            RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            cajaService.abrirCaja(restaurantId, montoInicial, currentUsername());
            redirect.addFlashAttribute("mensajeExito", "Turno de caja abierto exitosamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/caja";
    }

    @PostMapping("/cerrar")
    public String cerrarCaja(
            @RequestParam(defaultValue = "0") BigDecimal efectivoContado,
            @RequestParam(required = false) String observaciones,
            RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            CierreCaja cerrado = cajaService.cerrarCaja(restaurantId, efectivoContado, observaciones, currentUsername());
            redirect.addFlashAttribute("mensajeExito",
                    "Turno de caja cerrado correctamente. Diferencia registrada: " + cerrado.getDiferencia());
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/caja";
    }

    private String currentUsername() {
        UserPrincipal up = TenantContext.getCurrentUser();
        return up != null ? up.getUsername() : "sistema";
    }
}
