package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.MesaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Repository.UserRep;
import com.example.rskitchen5.Security.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Controller
@RequestMapping("/configuracion")
public class ConfiguracionController {

    private static final BigDecimal MAX_TAX = new BigDecimal("50.00");
    private static final BigDecimal MAX_TIP = new BigDecimal("30.00");

    @Autowired
    private RestaurantRep restaurantRep;

    @Autowired
    private MesaRep mesaRep;

    @Autowired
    private UserRep userRep;

    @GetMapping
    public String mostrarConfiguracion(Model model, RedirectAttributes redirect) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirect.addFlashAttribute("mensajeError", "Debes iniciar sesión con un restaurante para editar su configuración fiscal.");
            return "redirect:/admin/restaurantes";
        }
        Restaurant restaurant = restaurantRep.findById(restaurantId).orElse(null);
        if (restaurant == null) {
            redirect.addFlashAttribute("mensajeError", "Restaurante no encontrado.");
            return "redirect:/home";
        }
        model.addAttribute("restaurant", restaurant);
        model.addAttribute("mesasActuales", mesaRep.findByRestaurantId(restaurantId).size());
        model.addAttribute("meserosActuales", userRep.findMeserosByRestaurantId(restaurantId).size());
        return "configuracion";
    }

    @PostMapping
    public String guardarConfiguracion(@ModelAttribute Restaurant form, RedirectAttributes redirect) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
            return "redirect:/admin/restaurantes";
        }
        Restaurant restaurant = restaurantRep.findById(restaurantId).orElse(null);
        if (restaurant == null) {
            redirect.addFlashAttribute("mensajeError", "Restaurante no encontrado.");
            return "redirect:/home";
        }

        // No permitir modificar correo, contraseña ni estado activo desde este formulario
        if (form.getNombre() != null && !form.getNombre().isBlank()) {
            restaurant.setNombre(form.getNombre().trim());
        }
        restaurant.setPais(nonBlankOrDefault(form.getPais(), "CO").toUpperCase());
        restaurant.setRazonSocial(trimOrNull(form.getRazonSocial()));
        restaurant.setEtiquetaIdFiscal(nonBlankOrDefault(form.getEtiquetaIdFiscal(), "NIT"));
        restaurant.setIdentificacionFiscal(trimOrNull(form.getIdentificacionFiscal()));
        restaurant.setDireccion(trimOrNull(form.getDireccion()));
        restaurant.setCiudad(trimOrNull(form.getCiudad()));
        restaurant.setTelefono(trimOrNull(form.getTelefono()));
        restaurant.setRegimenFiscal(trimOrNull(form.getRegimenFiscal()));
        restaurant.setMoneda(nonBlankOrDefault(form.getMoneda(), "COP").toUpperCase());
        restaurant.setSimboloMoneda(nonBlankOrDefault(form.getSimboloMoneda(), "$"));
        restaurant.setImpuestoTipo(nonBlankOrDefault(form.getImpuestoTipo(), "INC").toUpperCase());
        restaurant.setImpuestoPorcentaje(clamp(form.getImpuestoPorcentaje(), BigDecimal.ZERO, MAX_TAX));
        restaurant.setPrecioIncluyeImpuesto(form.isPrecioIncluyeImpuesto());
        restaurant.setPropinaSugeridaPorcentaje(clamp(form.getPropinaSugeridaPorcentaje(), BigDecimal.ZERO, MAX_TIP));
        restaurant.setPrefijoFactura(nonBlankOrDefault(form.getPrefijoFactura(), "POS-"));
        long consecutivo = (form.getConsecutivoFactura() != null && form.getConsecutivoFactura() >= 1L)
                ? form.getConsecutivoFactura()
                : 1L;
        restaurant.setConsecutivoFactura(consecutivo);
        restaurant.setTituloDocumento(nonBlankOrDefault(form.getTituloDocumento(), "Comprobante de Consumo / POS"));
        restaurant.setResolucionFiscal(trimOrNull(form.getResolucionFiscal()));
        restaurant.setPieLegal(trimOrNull(form.getPieLegal()));
        restaurant.setLogoUrl(trimOrNull(form.getLogoUrl()));

        // Configuración de facturación electrónica (no permitir modificar plan ni cuotas desde aquí)
        restaurant.setFeHabilitada(form.isFeHabilitada());
        restaurant.setFeProveedor(nonBlankOrDefault(form.getFeProveedor(), "SIMULADO").toUpperCase());
        restaurant.setFeAmbiente(nonBlankOrDefault(form.getFeAmbiente(), "PRUEBAS").toUpperCase());
        restaurant.setFeEndpointUrl(trimOrNull(form.getFeEndpointUrl()));
        if (form.getFeApiKey() != null && !form.getFeApiKey().isBlank()) {
            restaurant.setFeApiKey(form.getFeApiKey().trim());
        }

        restaurantRep.save(restaurant);
        redirect.addFlashAttribute("mensajeExito", "Configuración fiscal y de facturación guardada correctamente.");
        return "redirect:/configuracion";
    }

    private BigDecimal clamp(BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value == null || value.compareTo(min) < 0) {
            return min.setScale(2, RoundingMode.HALF_UP);
        }
        if (value.compareTo(max) > 0) {
            return max.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String nonBlankOrDefault(String val, String def) {
        return (val != null && !val.isBlank()) ? val.trim() : def;
    }

    private String trimOrNull(String val) {
        return (val != null && !val.isBlank()) ? val.trim() : null;
    }
}
