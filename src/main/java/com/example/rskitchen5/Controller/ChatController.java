package com.example.rskitchen5.Controller;

import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Service.ChatbotService;
import com.example.rskitchen5.Service.SaasPlanService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatbotService chatbotService;

    @Autowired
    private SaasPlanService saasPlanService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping
    public ResponseEntity<Map<String, Object>> chat(@RequestBody String body) {
        String pregunta = extractMessage(body);
        if (pregunta == null || pregunta.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "La pregunta no puede estar vacía.",
                    "response", "Por favor escribe una pregunta para el asistente."
            ));
        }

        Long restaurantId = TenantContext.getCurrentRestaurantId();
        SaasPlanService.UsoIaDTO uso = null;
        if (restaurantId != null) {
            try {
                uso = saasPlanService.consumirCuotaIa(restaurantId);
            } catch (SaasPlanService.CuotaIaExcedidaException e) {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("error", e.getMessage());
                err.put("response", "⚠️ " + e.getMessage());
                err.put("used", e.getUsadas());
                err.put("limit", e.getLimite());
                err.put("periodo", e.getPeriodo());
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(err);
            }
        }

        String respuesta = chatbotService.askQuestion(pregunta);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("response", respuesta);
        if (uso != null) {
            payload.put("used", uso.usadas());
            payload.put("limit", uso.limite());
            payload.put("periodo", uso.periodo());
        }
        return ResponseEntity.ok(payload);
    }

    private String extractMessage(String rawBody) {
        if (rawBody == null) {
            return null;
        }
        String trimmed = rawBody.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("{")) {
            try {
                JsonNode node = objectMapper.readTree(trimmed);
                for (String key : new String[]{"message", "pregunta", "prompt", "text"}) {
                    JsonNode val = node.get(key);
                    if (val != null && val.isTextual()) {
                        return val.asText().trim();
                    }
                }
            } catch (Exception ignored) {
                // Fallback a texto plano
            }
        }
        return trimmed;
    }
}
