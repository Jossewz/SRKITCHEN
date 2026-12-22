package com.example.rskitchen5.Service;

import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.MesaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Repository.UserRep;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;

@Service
public class SaasPlanService {

    public record UsoIaDTO(int usadas, int limite, String periodo) {}

    public static class CuotaIaExcedidaException extends RuntimeException {
        private final int usadas;
        private final int limite;
        private final String periodo;

        public CuotaIaExcedidaException(int usadas, int limite, String periodo) {
            super("Has alcanzado el límite mensual de consultas IA (" + usadas + "/" + limite + ") para el periodo " + periodo + ". Actualiza tu plan para continuar.");
            this.usadas = usadas;
            this.limite = limite;
            this.periodo = periodo;
        }

        public int getUsadas() {
            return usadas;
        }

        public int getLimite() {
            return limite;
        }

        public String getPeriodo() {
            return periodo;
        }
    }

    @Autowired
    private RestaurantRep restaurantRep;

    @Autowired
    private MesaRep mesaRep;

    @Autowired
    private UserRep userRep;

    public void aplicarPresetPlan(Restaurant r, String planCodigo) {
        if (r == null) return;
        String codigo = (planCodigo != null && !planCodigo.isBlank()) ? planCodigo.trim().toUpperCase() : "TRIAL";
        r.setPlanCodigo(codigo);
        switch (codigo) {
            case "BASICO" -> {
                r.setMaxMesas(20);
                r.setMaxMeseros(8);
                r.setMaxConsultasIaMes(200);
            }
            case "PRO" -> {
                r.setMaxMesas(60);
                r.setMaxMeseros(25);
                r.setMaxConsultasIaMes(1000);
            }
            case "ENTERPRISE" -> {
                r.setMaxMesas(500);
                r.setMaxMeseros(200);
                r.setMaxConsultasIaMes(10000);
            }
            default -> {
                r.setPlanCodigo("TRIAL");
                r.setMaxMesas(15);
                r.setMaxMeseros(5);
                r.setMaxConsultasIaMes(100);
            }
        }
    }

    public static boolean esSuscripcionVigente(Restaurant r) {
        return obtenerMotivoBloqueo(r) == null;
    }

    public static String obtenerMotivoBloqueo(Restaurant r) {
        if (r == null) {
            return "El restaurante no existe.";
        }
        if (!r.isActivo()) {
            return "El restaurante se encuentra desactivado.";
        }
        if ("SUSPENDIDA".equalsIgnoreCase(r.getEstadoSuscripcion())) {
            return "La suscripción del restaurante se encuentra suspendida.";
        }
        if (r.getSuscripcionVenceEn() != null && r.getSuscripcionVenceEn().isBefore(LocalDate.now())) {
            return "La suscripción del restaurante venció el " + r.getSuscripcionVenceEn() + ".";
        }
        return null;
    }

    public void validarLimiteMesas(Long restaurantId) {
        if (restaurantId == null) {
            throw new IllegalStateException("No se pudo identificar el restaurante activo.");
        }
        Restaurant r = restaurantRep.findById(restaurantId)
                .orElseThrow(() -> new IllegalStateException("Restaurante no encontrado."));
        int actuales = mesaRep.findByRestaurantId(restaurantId).size();
        int limite = r.getMaxMesas();
        if (actuales >= limite) {
            throw new IllegalStateException("Límite de mesas alcanzado para tu plan " + r.getPlanCodigo()
                    + " (" + actuales + "/" + limite + "). Solicita una actualización de plan.");
        }
    }

    public void validarLimiteMeseros(Long restaurantId) {
        if (restaurantId == null) {
            throw new IllegalStateException("No se pudo identificar el restaurante activo.");
        }
        Restaurant r = restaurantRep.findById(restaurantId)
                .orElseThrow(() -> new IllegalStateException("Restaurante no encontrado."));
        int actuales = userRep.findMeserosByRestaurantId(restaurantId).size();
        int limite = r.getMaxMeseros();
        if (actuales >= limite) {
            throw new IllegalStateException("Límite de meseros alcanzado para tu plan " + r.getPlanCodigo()
                    + " (" + actuales + "/" + limite + "). Solicita una actualización de plan.");
        }
    }

    @Transactional
    public UsoIaDTO consumirCuotaIa(Long restaurantId) {
        if (restaurantId == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No se pudo identificar el restaurante activo.");
        }
        Restaurant r = restaurantRep.findById(restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurante no encontrado."));

        String periodoActual = YearMonth.now().toString();
        if (!periodoActual.equals(r.getPeriodoIaActual())) {
            r.setPeriodoIaActual(periodoActual);
            r.setConsultasIaMesActual(0);
        }

        int usadas = r.getConsultasIaMesActual();
        int limite = r.getMaxConsultasIaMes();
        if (usadas >= limite) {
            throw new CuotaIaExcedidaException(usadas, limite, periodoActual);
        }

        int nuevoTotal = usadas + 1;
        r.setConsultasIaMesActual(nuevoTotal);
        restaurantRep.save(r);
        return new UsoIaDTO(nuevoTotal, limite, periodoActual);
    }

    public Optional<Restaurant> obtenerRestaurante(Long restaurantId) {
        if (restaurantId == null) {
            return Optional.empty();
        }
        return restaurantRep.findById(restaurantId);
    }
}
