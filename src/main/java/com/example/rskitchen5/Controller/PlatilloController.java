package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.Platillo;
import com.example.rskitchen5.Model.PlatilloIngrediente;
import com.example.rskitchen5.Model.Producto;
import com.example.rskitchen5.Repository.PlatilloRep;
import com.example.rskitchen5.Repository.ProductoRep;
import com.example.rskitchen5.Security.TenantContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/platillos")
public class PlatilloController {

    private static final Logger log = LoggerFactory.getLogger(PlatilloController.class);

    @Autowired
    private PlatilloRep platilloRep;

    @Autowired
    private ProductoRep productoRep;

    public String getAllPlatillos(Model model) {
        return getAllPlatillos("", "", 0, 10, model);
    }

    @GetMapping
    public String getAllPlatillos(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "estado", required = false, defaultValue = "") String estado,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size,
            Model model) {
        int safePage = Math.max(page, 0);
        int safeSize = (size == 10 || size == 20 || size == 50) ? size : 10;
        String cleanQ = q != null ? q.trim().toLowerCase() : "";
        String cleanEstado = estado != null ? estado.trim().toUpperCase() : "";

        Map<String, String> estadoOptions = new LinkedHashMap<>();
        estadoOptions.put("", "Toda disponibilidad");
        estadoOptions.put("DISPONIBLE", "Disponibles");
        estadoOptions.put("SIN_STOCK", "Sin stock");

        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "name"));
            Page<Platillo> platillosPage;

            if (restaurantId == null) {
                platillosPage = Page.empty(pageable);
            } else if ("DISPONIBLE".equals(cleanEstado) || "SIN_STOCK".equals(cleanEstado)) {
                boolean wantDisponible = "DISPONIBLE".equals(cleanEstado);
                List<Platillo> filtered = platilloRep.findByRestaurantId(restaurantId).stream()
                        .filter(p -> cleanQ.isEmpty() || (p.getName() != null && p.getName().toLowerCase().contains(cleanQ)))
                        .filter(p -> p.isDisponible() == wantDisponible)
                        .sorted((a, b) -> String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName())))
                        .toList();
                int start = Math.min((int) pageable.getOffset(), filtered.size());
                int end = Math.min(start + pageable.getPageSize(), filtered.size());
                platillosPage = new PageImpl<>(filtered.subList(start, end), pageable, filtered.size());
            } else {
                Page<Platillo> found = platilloRep.searchByRestaurantId(restaurantId, cleanQ, pageable);
                platillosPage = (found != null) ? found : Page.empty(pageable);
            }

            List<Producto> productos = (restaurantId != null)
                    ? productoRep.findByRestaurantId(restaurantId)
                    : Collections.emptyList();

            model.addAttribute("platillos", platillosPage.getContent());
            model.addAttribute("pageObj", platillosPage);
            model.addAttribute("q", q != null ? q.trim() : "");
            model.addAttribute("estado", cleanEstado);
            model.addAttribute("size", safeSize);
            model.addAttribute("estadoOptions", estadoOptions);
            model.addAttribute("productos", productos);
            model.addAttribute("platilloNuevo", new Platillo());

            return "platillos";

        } catch (Exception e) {
            log.error("Error al cargar los platillos", e);

            model.addAttribute("platillos", Collections.emptyList());
            model.addAttribute("pageObj", Page.empty());
            model.addAttribute("q", "");
            model.addAttribute("estado", "");
            model.addAttribute("size", safeSize);
            model.addAttribute("estadoOptions", estadoOptions);
            model.addAttribute("productos", Collections.emptyList());
            model.addAttribute("platilloNuevo", new Platillo());
            model.addAttribute("error", "Error al cargar los platillos");

            return "platillos";
        }
    }

    @PostMapping("/guardar")
    @Transactional
    public String crearPlatillo(
            @ModelAttribute("platilloNuevo") Platillo platillo,
            @RequestParam(value = "productoIds", required = false) List<Long> productoIds,
            @RequestParam(value = "cantidades", required = false) List<Double> cantidades,
            Model model) {

        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();

            if (restaurantId == null) {
                model.addAttribute("error", "No se puede guardar platillo sin un restaurante activo");
                return "redirect:/platillos";
            }

            platillo.setRestaurantId(restaurantId);
            if (platillo.getCant() == null) {
                platillo.setCant("");
            }

            agregarIngredientes(platillo, productoIds, cantidades, restaurantId);

            platilloRep.save(platillo);

            return "redirect:/platillos";

        } catch (Exception e) {
            log.error("Error al guardar el platillo", e);
            model.addAttribute("error", "Error al guardar el platillo");
            return "redirect:/platillos?error=save";
        }
    }

    @PostMapping("/editar/{id}")
    @Transactional
    public String updatePlatillo(
            @PathVariable String id,
            @ModelAttribute Platillo platillo,
            @RequestParam(value = "productoIds", required = false) List<Long> productoIds,
            @RequestParam(value = "cantidades", required = false) List<Double> cantidades) {

        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                return "redirect:/platillos?error=update";
            }

            Optional<Platillo> existingOpt = platilloRep.findByIdAndRestaurantId(id, restaurantId);
            if (existingOpt.isEmpty()) {
                return "redirect:/platillos?error=notfound";
            }

            Platillo existingPlatillo = existingOpt.get();
            existingPlatillo.setName(platillo.getName());
            existingPlatillo.setPrice(platillo.getPrice());

            existingPlatillo.getIngredientes().clear();

            agregarIngredientes(existingPlatillo, productoIds, cantidades, restaurantId);

            platilloRep.save(existingPlatillo);

            return "redirect:/platillos";

        } catch (Exception e) {
            log.error("Error al actualizar platillo {}", id, e);
            return "redirect:/platillos?error=update";
        }
    }

    @PostMapping("/eliminar/{id}")
    public String deletePlatillo(@PathVariable String id) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                return "redirect:/platillos?error=delete";
            }

            Optional<Platillo> existingOpt = platilloRep.findByIdAndRestaurantId(id, restaurantId);
            if (existingOpt.isEmpty()) {
                return "redirect:/platillos?error=notfound";
            }

            platilloRep.delete(existingOpt.get());

            return "redirect:/platillos";

        } catch (Exception e) {
            log.error("Error al eliminar platillo {}", id, e);
            return "redirect:/platillos?error=delete";
        }
    }

    @GetMapping("/editar/{id}")
    public String mostrarFormularioEditarPlatillo(
            @PathVariable String id,
            Model model) {

        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                return "redirect:/platillos?error=edit";
            }

            Platillo platillo = platilloRep.findByIdAndRestaurantId(id, restaurantId)
                    .orElseThrow(() -> new IllegalArgumentException("Platillo no encontrado"));

            List<Producto> productos = productoRep.findByRestaurantId(restaurantId);

            model.addAttribute("platillo", platillo);
            model.addAttribute("productos", productos);

            return "editar-platillo";

        } catch (Exception e) {
            log.error("Error al cargar edición de platillo {}", id, e);
            return "redirect:/platillos?error=edit";
        }
    }

    private void agregarIngredientes(Platillo platillo, List<Long> productoIds, List<Double> cantidades, Long restaurantId) {
        if (productoIds == null || cantidades == null) {
            return;
        }
        for (int i = 0; i < productoIds.size(); i++) {
            Long prodId = productoIds.get(i);
            Double cant = (i < cantidades.size() && cantidades.get(i) != null)
                    ? cantidades.get(i)
                    : 1.0;

            if (prodId != null && cant > 0) {
                Optional<Producto> prodOpt = productoRep.findByIdAndRestaurantId(prodId, restaurantId);
                if (prodOpt.isPresent()) {
                    PlatilloIngrediente pi = new PlatilloIngrediente(platillo, prodOpt.get(), cant);
                    platillo.addIngrediente(pi);
                }
            }
        }
    }
}
