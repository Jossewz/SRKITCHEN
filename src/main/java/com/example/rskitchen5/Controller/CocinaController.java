package com.example.rskitchen5.Controller;

import com.example.rskitchen5.DTO.EstadoPedidoDTO;
import com.example.rskitchen5.Model.Pedido;
import com.example.rskitchen5.Repository.PedidoRep;
import com.example.rskitchen5.Security.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/cocina")
public class CocinaController {

    private static final List<EstadoPedidoDTO> ESTADOS_ACTIVOS_KDS = List.of(
            EstadoPedidoDTO.PENDIENTE,
            EstadoPedidoDTO.EN_PREPARACION,
            EstadoPedidoDTO.LISTO
    );

    @Autowired
    private PedidoRep pedidoRep;

    @GetMapping
    public String verTableroCocina(Model model) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        List<Pedido> activos = (restaurantId != null)
                ? pedidoRep.findByRestaurantIdAndEstadoPedidoInOrderByFechaAsc(restaurantId, ESTADOS_ACTIVOS_KDS)
                : Collections.emptyList();

        List<Pedido> pendientes = activos.stream()
                .filter(p -> p.getEstadoPedido() == EstadoPedidoDTO.PENDIENTE)
                .toList();
        List<Pedido> enPreparacion = activos.stream()
                .filter(p -> p.getEstadoPedido() == EstadoPedidoDTO.EN_PREPARACION)
                .toList();
        List<Pedido> listos = activos.stream()
                .filter(p -> p.getEstadoPedido() == EstadoPedidoDTO.LISTO)
                .toList();

        model.addAttribute("pendientes", pendientes);
        model.addAttribute("enPreparacion", enPreparacion);
        model.addAttribute("listos", listos);
        model.addAttribute("totalActivos", activos.size());
        return "cocina";
    }

    @PostMapping("/estado/{id}")
    public String cambiarEstadoPedido(
            @PathVariable String id,
            @RequestParam EstadoPedidoDTO estado,
            RedirectAttributes redirect) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
            return "redirect:/cocina";
        }
        Optional<Pedido> opt = pedidoRep.findByIdAndRestaurantId(id, restaurantId);
        if (opt.isEmpty()) {
            redirect.addFlashAttribute("mensajeError", "Pedido no encontrado.");
            return "redirect:/cocina";
        }
        Pedido pedido = opt.get();
        if (pedido.getEstadoPedido() == EstadoPedidoDTO.ANULADO) {
            redirect.addFlashAttribute("mensajeError", "No se puede modificar una comanda anulada.");
            return "redirect:/cocina";
        }
        pedido.setEstadoPedido(estado);
        pedidoRep.save(pedido);
        redirect.addFlashAttribute("mensajeExito", "Comanda #" + pedido.getId() + " actualizada a " + estado.name().replace('_', ' ') + ".");
        return "redirect:/cocina";
    }
}
