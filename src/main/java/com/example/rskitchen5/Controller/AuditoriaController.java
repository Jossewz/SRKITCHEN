package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.AuditLog;
import com.example.rskitchen5.Repository.AuditLogRep;
import com.example.rskitchen5.Security.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/auditoria")
public class AuditoriaController {

    @Autowired
    private AuditLogRep auditLogRep;

    @GetMapping
    public String listarAuditoria(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "estado", required = false, defaultValue = "") String estado,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            @RequestParam(value = "size", required = false, defaultValue = "20") int size,
            Model model) {

        Long restaurantId = TenantContext.getCurrentRestaurantId();
        int safePage = Math.max(page, 0);
        int safeSize = (size == 10 || size == 20 || size == 50) ? size : 20;
        String cleanQ = q != null ? q.trim().toLowerCase() : "";
        String cleanAccion = estado != null ? estado.trim().toUpperCase() : "";

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "fecha"));
        Page<AuditLog> logsPage = (restaurantId != null)
                ? auditLogRep.searchByRestaurantId(restaurantId, cleanQ, cleanAccion, pageable)
                : Page.empty(pageable);

        Map<String, String> estadoOptions = new LinkedHashMap<>();
        estadoOptions.put("", "Todas las acciones");
        estadoOptions.put("REASIGNAR_MESERO", "Reasignación de mesero");
        estadoOptions.put("ANULAR_PEDIDO", "Anulación de comanda");
        estadoOptions.put("CANCELAR_MESA", "Cancelación de mesa");
        estadoOptions.put("ANULAR_FACTURA", "Anulación de factura");

        model.addAttribute("logs", logsPage.getContent());
        model.addAttribute("pageObj", logsPage);
        model.addAttribute("q", q != null ? q.trim() : "");
        model.addAttribute("estado", cleanAccion);
        model.addAttribute("size", safeSize);
        model.addAttribute("estadoOptions", estadoOptions);

        return "auditoria";
    }
}
