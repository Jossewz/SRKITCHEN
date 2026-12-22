package com.example.rskitchen5.Controller;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Security.UserPrincipal;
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

    @GetMapping({ "", "/{id}" })
    public String mostrarFacturasOFactura(
            @PathVariable(required = false) String id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "fecha"));
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        Page<Factura> facturasPage = (restaurantId != null)
                ? facturaRep.findByRestaurantId(restaurantId, pageable)
                : Page.empty();

        model.addAttribute("facturas", facturasPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", facturasPage.getTotalPages());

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
