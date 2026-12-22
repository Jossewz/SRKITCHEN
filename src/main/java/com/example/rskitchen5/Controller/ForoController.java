package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.Foro;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Service.ForoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ForoController {

    private final ForoService foroService;

    @Autowired
    public ForoController(ForoService foroService) {
        this.foroService = foroService;
    }

    @GetMapping("/foro")
    public String verForo(Model model) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        List<Foro> foros = foroService.obtenerForosPorRestaurante(restaurantId);
        model.addAttribute("foros", foros);
        return "foro";
    }

    @PostMapping("/foro")
    public String crearComentario(@RequestParam("Fnombre") String fnombre,
                                  @RequestParam("Fcomentario") String fcomentario,
                                  RedirectAttributes redirectAttributes) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirectAttributes.addFlashAttribute("mensajeError", "No se puede publicar sin un restaurante activo.");
            return "redirect:/foro";
        }
        foroService.crearComentario(fnombre, fcomentario, restaurantId);
        redirectAttributes.addFlashAttribute("message", "Comentario enviado con éxito.");
        return "redirect:/foro";
    }
}
