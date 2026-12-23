package com.example.rskitchen5.Controller;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Security.UserPrincipal;
import com.example.rskitchen5.Service.AuditLogService;
import com.example.rskitchen5.Service.FacturaService;
import com.example.rskitchen5.Service.FacturacionElectronicaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/factura")
public class FacturaController {

    @Autowired
    private FacturaRep facturaRep;

    @Autowired
    private FacturaService facturaService;

    @Autowired
    private RestaurantRep restaurantRep;

    @Autowired
    private FacturacionElectronicaService facturacionElectronicaService;

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping({ "", "/{id}" })
    public String mostrarFacturasOFactura(
            @PathVariable(required = false) String id,
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "estado", required = false, defaultValue = "") String estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        int safePage = Math.max(page, 0);
        int safeSize = (size == 10 || size == 20 || size == 50) ? size : 10;
        String cleanQ = q != null ? q.trim().toLowerCase() : "";
        String cleanEstado = estado != null ? estado.trim().toUpperCase() : "";
        EstadoFacturaDTO estadoEnum = null;
        if (!cleanEstado.isEmpty()) {
            try {
                estadoEnum = EstadoFacturaDTO.valueOf(cleanEstado);
            } catch (IllegalArgumentException ignored) {
                cleanEstado = "";
            }
        }

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "fecha"));
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        Page<Factura> facturasPage = (restaurantId != null)
                ? facturaRep.searchByRestaurantId(restaurantId, cleanQ, estadoEnum, pageable)
                : Page.empty(pageable);

        Map<String, String> estadoOptions = new LinkedHashMap<>();
        estadoOptions.put("", "Todos los estados");
        estadoOptions.put("PENDIENTE", "Pendientes");
        estadoOptions.put("APROBADA", "Pagadas");
        estadoOptions.put("ANULADA", "Anuladas");

        model.addAttribute("facturas", facturasPage.getContent());
        model.addAttribute("pageObj", facturasPage);
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", facturasPage.getTotalPages());
        model.addAttribute("q", q != null ? q.trim() : "");
        model.addAttribute("estado", cleanEstado);
        model.addAttribute("size", safeSize);
        model.addAttribute("estadoOptions", estadoOptions);

        if (id != null && restaurantId != null) {
            facturaRep.findByIdAndRestaurantId(id, restaurantId)
                    .ifPresent(f -> model.addAttribute("factura", f));
        }

        return "factura";
    }

    @GetMapping("/imprimir/{id}")
    public String imprimirFactura(
            @PathVariable String id,
            @RequestParam(defaultValue = "false") boolean autoPrint,
            Model model) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada");
        }
        Factura factura = facturaService.getByIdAndRestaurantId(id, restaurantId);
        if (factura == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada");
        }
        Restaurant restaurant = restaurantRep.findById(restaurantId).orElse(null);
        model.addAttribute("factura", factura);
        model.addAttribute("restaurant", restaurant);
        model.addAttribute("autoPrint", autoPrint);
        return "factura-imprimir";
    }

    @GetMapping("/detalle/{id}")
    public String detalleFactura(@PathVariable String id, Model model) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada");
        }
        Factura factura = facturaService.getByIdAndRestaurantId(id, restaurantId);
        if (factura == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada");
        }
        Restaurant restaurant = restaurantRep.findById(restaurantId).orElse(null);
        model.addAttribute("factura", factura);
        model.addAttribute("restaurant", restaurant);
        return "fragments/detalle-factura :: detalle";
    }

    @PostMapping("/anular/{id}")
    public String anularFactura(
            @PathVariable String id,
            @RequestParam("motivo") String motivo,
            RedirectAttributes redirect) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
            return "redirect:/factura";
        }
        if (motivo == null || motivo.trim().isEmpty()) {
            redirect.addFlashAttribute("mensajeError", "Debes indicar un motivo para anular la factura.");
            return "redirect:/factura";
        }
        Optional<Factura> opt = facturaRep.findByIdAndRestaurantId(id, restaurantId);
        if (opt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada");
        }
        Factura factura = opt.get();
        if (factura.getEstado() == EstadoFacturaDTO.ANULADA) {
            redirect.addFlashAttribute("mensajeError", "La factura ya se encuentra anulada.");
            return "redirect:/factura";
        }
        UserPrincipal up = TenantContext.getCurrentUser();
        factura.setEstado(EstadoFacturaDTO.ANULADA);
        factura.setPagada(false);
        factura.setMotivoAnulacion(motivo.trim());
        factura.setAnuladoPor(up != null ? up.getUsername() : "sistema");
        factura.setFechaAnulacion(LocalDateTime.now());
        facturaRep.save(factura);

        auditLogService.registrar(
                restaurantId,
                "ANULAR_FACTURA",
                "FACTURA",
                factura.getFolioVisible(),
                "ACTIVA / " + factura.getTotal(),
                "ANULADA",
                motivo.trim()
        );

        redirect.addFlashAttribute("mensajeExito", "Factura " + factura.getFolioVisible() + " anulada correctamente.");
        return "redirect:/factura";
    }

    @PostMapping("/emitir-electronica/{id}")
    public String emitirElectronica(@PathVariable String id, RedirectAttributes redirect) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
            return "redirect:/factura";
        }
        try {
            Factura factura = facturacionElectronicaService.emitirFacturaElectronica(id, restaurantId);
            redirect.addFlashAttribute("mensajeExito",
                    "Factura electrónica emitida para " + factura.getFolioVisible() + " (Estado: " + factura.getFeEstado() + ").");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/factura";
    }
}
