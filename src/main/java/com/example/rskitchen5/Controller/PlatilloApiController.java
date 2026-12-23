package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Model.Platillo;
import com.example.rskitchen5.Repository.PlatilloRep;
import com.example.rskitchen5.Security.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/platillos")
public class PlatilloApiController {

    @Autowired
    private PlatilloRep platilloRep;

    @GetMapping("/buscar")
    public ResponseEntity<List<Map<String, Object>>> buscarPlatillos(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "limit", required = false, defaultValue = "10") int limit) {
        Long restaurantId = TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            return ResponseEntity.ok(List.of());
        }
        int safeLimit = Math.max(1, Math.min(limit, 25));
        String cleanQ = q != null ? q.trim().toLowerCase() : "";

        List<Platillo> platillos = platilloRep
                .searchByRestaurantId(restaurantId, cleanQ, PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.ASC, "name")))
                .getContent();

        List<Map<String, Object>> result = platillos.stream().map(p -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getIdLong());
            item.put("name", p.getName());
            item.put("price", p.getPrice());
            item.put("category", p.getCant() != null ? p.getCant() : "");
            item.put("disponible", p.isDisponible());
            return item;
        }).toList();

        return ResponseEntity.ok(result);
    }
}
