package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.Producto;
import com.example.rskitchen5.Repository.ProductoRep;
import com.example.rskitchen5.Security.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/producto")
public class ProductoController {

    @Autowired
    private ProductoRep productoRep;

    @GetMapping
    public String getAllProductos(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "estado", required = false, defaultValue = "") String estado,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size,
            Model model) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        int safePage = Math.max(page, 0);
        int safeSize = (size == 10 || size == 20 || size == 50) ? size : 10;
        String cleanQ = q != null ? q.trim().toLowerCase() : "";
        String cleanEstado = estado != null ? estado.trim().toUpperCase() : "";

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "name"));
        Page<Producto> productosPage = (restaurantId != null)
                ? productoRep.searchByRestaurantId(restaurantId, cleanQ, cleanEstado, pageable)
                : Page.empty(pageable);

        List<Producto> todos = (restaurantId != null)
                ? productoRep.findByRestaurantId(restaurantId)
                : Collections.emptyList();
        long criticosCount = todos.stream().filter(p -> p.getStock() <= 5).count();

        Map<String, String> estadoOptions = new LinkedHashMap<>();
        estadoOptions.put("", "Todos los estados");
        estadoOptions.put("ACTIVO", "Activos");
        estadoOptions.put("INACTIVO", "Desactivados");
        estadoOptions.put("BAJO_STOCK", "Stock bajo (≤ 5)");

        model.addAttribute("productos", productosPage.getContent());
        model.addAttribute("pageObj", productosPage);
        model.addAttribute("q", q != null ? q.trim() : "");
        model.addAttribute("estado", cleanEstado);
        model.addAttribute("size", safeSize);
        model.addAttribute("estadoOptions", estadoOptions);
        model.addAttribute("criticosCount", criticosCount);
        if (!model.containsAttribute("productoForm")) {
            model.addAttribute("productoForm", new Producto());
        }
        return "productos";
    }

    /**
     * Método para agregar un nuevo producto.
     */
    @PostMapping({"/guardar", "/agregar"})
    public String agregarProducto(@ModelAttribute("productoForm") Producto producto, RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se puede agregar producto sin un restaurante activo.");
                return "redirect:/producto";
            }
            producto.setId(null);
            producto.setRestaurantId(restaurantId);
            producto.setActivo(true);
            if (producto.getUMedida() != null && !producto.getUMedida().trim().isEmpty()) {
                producto.setCant(producto.getUMedida());
            } else if (producto.getCant() != null && !producto.getCant().trim().isEmpty()) {
                producto.setUMedida(producto.getCant());
            }
            productoRep.save(producto);
            redirect.addFlashAttribute("mensajeExito", "Producto '" + producto.getName() + "' agregado exitosamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al agregar el producto.");
        }
        return "redirect:/producto";
    }

    /**
     * Muestra la vista con el producto a editar cargado en el formulario/modal.
     */
    @GetMapping("/editar/{id}")
    public String editarProducto(@PathVariable String id, Model model, RedirectAttributes redirect) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
            return "redirect:/producto";
        }
        Optional<Producto> productoOpt = productoRep.findByIdAndRestaurantId(id, restaurantId);
        if (productoOpt.isEmpty()) {
            redirect.addFlashAttribute("mensajeError", "Producto no encontrado.");
            return "redirect:/producto";
        }

        List<Producto> productos = productoRep.findByRestaurantId(restaurantId);
        model.addAttribute("productos", productos);
        model.addAttribute("criticosCount", productos.stream().filter(p -> p.getStock() <= 5).count());
        model.addAttribute("productoForm", productoOpt.get());
        return "productos";
    }

    /**
     * Método para procesar la actualización / edición del producto.
     */
    @PostMapping({"/actualizar", "/editar"})
    public String actualizarProducto(@ModelAttribute("productoForm") Producto producto, RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se puede actualizar producto sin un restaurante activo.");
                return "redirect:/producto";
            }
            if (producto.getIdLong() != null) {
                Optional<Producto> existingOpt = productoRep.findByIdAndRestaurantId(producto.getIdLong(), restaurantId);
                if (existingOpt.isEmpty()) {
                    redirect.addFlashAttribute("mensajeError", "Producto no encontrado.");
                    return "redirect:/producto";
                }
                Producto existing = existingOpt.get();
                existing.setName(producto.getName());
                if (producto.getDescripcion() != null && !producto.getDescripcion().isEmpty()) {
                    existing.setDescripcion(producto.getDescripcion());
                }
                if (producto.getUMedida() != null && !producto.getUMedida().trim().isEmpty()) {
                    existing.setUMedida(producto.getUMedida());
                    existing.setCant(producto.getUMedida());
                } else if (producto.getCant() != null && !producto.getCant().trim().isEmpty()) {
                    existing.setCant(producto.getCant());
                    existing.setUMedida(producto.getCant());
                }
                if (producto.getPrice() > 0) {
                    existing.setPrice(producto.getPrice());
                }
                existing.setStock(producto.getStock());
                existing.setActivo(producto.isActivo());
                productoRep.save(existing);
                redirect.addFlashAttribute("mensajeExito", "Producto '" + existing.getName() + "' actualizado exitosamente.");
                return "redirect:/producto";
            }

            producto.setRestaurantId(restaurantId);
            if (producto.getUMedida() != null && (producto.getCant() == null || producto.getCant().isEmpty())) {
                producto.setCant(producto.getUMedida());
            }
            productoRep.save(producto);
            redirect.addFlashAttribute("mensajeExito", "Producto guardado exitosamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al actualizar el producto.");
        }
        return "redirect:/producto";
    }

    /**
     * Método para desactivar un producto.
     */
    @PostMapping("/desactivar/{id}")
    public String desactivarProducto(@PathVariable String id, RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
                return "redirect:/producto";
            }
            Optional<Producto> opt = productoRep.findByIdAndRestaurantId(id, restaurantId);
            if (opt.isPresent()) {
                Producto producto = opt.get();
                producto.desactivar();
                productoRep.save(producto);
                redirect.addFlashAttribute("mensajeExito", "Producto '" + producto.getName() + "' desactivado exitosamente.");
            } else {
                redirect.addFlashAttribute("mensajeError", "Producto no encontrado.");
            }
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al desactivar el producto.");
        }
        return "redirect:/producto";
    }

    @GetMapping("/desactivar/{id}")
    public String desactivarProductoGet(@PathVariable String id, RedirectAttributes redirect) {
        return desactivarProducto(id, redirect);
    }

    /**
     * Método para activar un producto.
     */
    @PostMapping("/activar/{id}")
    public String activarProducto(@PathVariable String id, RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
                return "redirect:/producto";
            }
            Optional<Producto> opt = productoRep.findByIdAndRestaurantId(id, restaurantId);
            if (opt.isPresent()) {
                Producto producto = opt.get();
                producto.activar();
                productoRep.save(producto);
                redirect.addFlashAttribute("mensajeExito", "Producto '" + producto.getName() + "' activado exitosamente.");
            } else {
                redirect.addFlashAttribute("mensajeError", "Producto no encontrado.");
            }
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al activar el producto.");
        }
        return "redirect:/producto";
    }

    @GetMapping("/activar/{id}")
    public String activarProductoGet(@PathVariable String id, RedirectAttributes redirect) {
        return activarProducto(id, redirect);
    }

    /**
     * Alternar estado activo / desactivado del producto.
     */
    @PostMapping("/{id}/toggle-estado")
    public String toggleEstadoProducto(@PathVariable String id, RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
                return "redirect:/producto";
            }
            Optional<Producto> opt = productoRep.findByIdAndRestaurantId(id, restaurantId);
            if (opt.isPresent()) {
                Producto producto = opt.get();
                boolean nuevoEstado = !producto.isActivo();
                producto.setActivo(nuevoEstado);
                productoRep.save(producto);
                String estadoStr = nuevoEstado ? "activado" : "desactivado";
                redirect.addFlashAttribute("mensajeExito", "Producto '" + producto.getName() + "' " + estadoStr + " correctamente.");
            } else {
                redirect.addFlashAttribute("mensajeError", "Producto no encontrado.");
            }
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al cambiar el estado del producto.");
        }
        return "redirect:/producto";
    }

    @GetMapping("/{id}/toggle-estado")
    public String toggleEstadoProductoGet(@PathVariable String id, RedirectAttributes redirect) {
        return toggleEstadoProducto(id, redirect);
    }

    @GetMapping("/eliminar/{id}")
    public String eliminarProducto(@PathVariable String id, RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
                return "redirect:/producto";
            }
            Optional<Producto> opt = productoRep.findByIdAndRestaurantId(id, restaurantId);
            if (opt.isEmpty()) {
                redirect.addFlashAttribute("mensajeError", "Producto no encontrado.");
                return "redirect:/producto";
            }
            productoRep.delete(opt.get());
            redirect.addFlashAttribute("mensajeExito", "Producto eliminado del inventario correctamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al eliminar el producto.");
        }
        return "redirect:/producto";
    }
}
