package com.example.rskitchen5.Controller;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Pago;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Repository.PagoRep;
import com.example.rskitchen5.Repository.PedidoRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Service.FacturacionFiscalService;
import com.example.rskitchen5.Service.InventarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/pagos")
public class PagoController {

    @Autowired
    private PagoRep pagoRep;

    @Autowired
    private FacturaRep facturaRep;

    @Autowired
    private PedidoRep pedidoRep;

    @Autowired
    private RestaurantRep restaurantRep;

    @Autowired
    private FacturacionFiscalService facturacionFiscalService;

    @Autowired
    private InventarioService inventarioService;

    @GetMapping("/nuevo/{facturaId}")
    public String mostrarFormularioPago(@PathVariable String facturaId, Model model) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada");
        }
        Factura factura = facturaRep.findByIdAndRestaurantId(facturaId, restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada"));
        Restaurant restaurant = restaurantRep.findById(restaurantId).orElse(null);
        BigDecimal brutoItems = facturacionFiscalService.calcularBrutoItems(factura.getItems());
        if (brutoItems.compareTo(BigDecimal.ZERO) == 0 && factura.getTotal() > 0) {
            brutoItems = BigDecimal.valueOf(factura.getTotal());
        }

        model.addAttribute("factura", factura);
        model.addAttribute("restaurant", restaurant);
        model.addAttribute("brutoItems", brutoItems);
        return "pago_form";
    }

    @PostMapping("/procesar")
    @Transactional
    public String procesarPago(@RequestParam String facturaId,
            @RequestParam String metodo,
            @RequestParam double monto,
            @RequestParam(required = false, defaultValue = "0") BigDecimal descuento,
            @RequestParam(required = false, defaultValue = "0") BigDecimal propina,
            @RequestParam(required = false) String clienteNombre,
            @RequestParam(required = false) String clienteDocumento,
            @RequestParam(required = false) String clienteCorreo,
            @RequestParam(required = false) boolean imprimirCopia,
            RedirectAttributes redirect) {

        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada");
        }

        Factura factura = facturaRep.findByIdAndRestaurantId(facturaId, restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada"));

        BigDecimal totalFinal = facturacionFiscalService.liquidarPagoFactura(
                factura,
                descuento,
                propina,
                BigDecimal.valueOf(monto),
                metodo,
                clienteNombre,
                clienteDocumento,
                clienteCorreo
        );

        Pago pago = new Pago();
        pago.setFacturaId(facturaId);
        pago.setMetodo(metodo);
        pago.setMonto(totalFinal.doubleValue());
        pago.setFecha(LocalDateTime.now());
        pago.setImprimirCopia(imprimirCopia);
        pago.setRestaurantId(restaurantId);
        pagoRep.save(pago);

        boolean yaPagada = factura.isPagada();
        factura.setEstado(EstadoFacturaDTO.APROBADA);
        factura.setPagada(true);
        facturaRep.save(factura);

        if (factura.getPedidoId() != null) {
            pedidoRep.findByIdAndRestaurantId(factura.getPedidoId(), restaurantId).ifPresent(pedido -> {
                pedido.setPagado(true);
                pedidoRep.save(pedido);
            });
        }

        if (!yaPagada) {
            inventarioService.descontarStockPorFactura(factura);
        }

        redirect.addFlashAttribute("msg", "Pago procesado exitosamente. Stock de productos actualizado.");

        if (imprimirCopia) {
            return "redirect:/factura/imprimir/" + facturaId + "?autoPrint=true";
        }
        return "redirect:/factura/" + facturaId;
    }
}
