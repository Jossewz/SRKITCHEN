package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Service.FacturaService;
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

@Controller
@RequestMapping("/factura")
public class FacturaController {

    @Autowired
    private FacturaRep facturaRep;

    @Autowired
    private FacturaService facturaService;

    @Autowired
    private RestaurantRep restaurantRep;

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
}
