package com.example.rskitchen5.service;

import com.example.rskitchen5.Model.Mesa;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Model.User;
import com.example.rskitchen5.Repository.MesaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Repository.UserRep;
import com.example.rskitchen5.Service.SaasPlanService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaasPlanServiceTest {

    @Mock
    private RestaurantRep restaurantRep;

    @Mock
    private MesaRep mesaRep;

    @Mock
    private UserRep userRep;

    @InjectMocks
    private SaasPlanService saasPlanService;

    @Test
    @DisplayName("Debe aplicar correctamente los presets de plan SaaS")
    void testAplicarPresetPlan() {
        Restaurant r = new Restaurant();
        saasPlanService.aplicarPresetPlan(r, "PRO");
        assertEquals("PRO", r.getPlanCodigo());
        assertEquals(60, r.getMaxMesas());
        assertEquals(25, r.getMaxMeseros());
        assertEquals(1000, r.getMaxConsultasIaMes());
    }

    @Test
    @DisplayName("Debe bloquear suscripciones suspendidas o vencidas")
    void testObtenerMotivoBloqueo() {
        Restaurant r = new Restaurant();
        r.setActivo(true);
        r.setEstadoSuscripcion("ACTIVA");
        assertNull(SaasPlanService.obtenerMotivoBloqueo(r));

        r.setEstadoSuscripcion("SUSPENDIDA");
        assertNotNull(SaasPlanService.obtenerMotivoBloqueo(r));

        r.setEstadoSuscripcion("ACTIVA");
        r.setSuscripcionVenceEn(LocalDate.now().minusDays(1));
        assertNotNull(SaasPlanService.obtenerMotivoBloqueo(r));

        r.setSuscripcionVenceEn(LocalDate.now().plusDays(10));
        assertNull(SaasPlanService.obtenerMotivoBloqueo(r));
    }

    @Test
    @DisplayName("Debe impedir crear mesas o meseros cuando se alcanza el límite del plan")
    void testValidarLimites() {
        Restaurant r = new Restaurant();
        r.setId(1L);
        r.setPlanCodigo("TRIAL");
        r.setMaxMesas(1);
        r.setMaxMeseros(1);

        when(restaurantRep.findById(1L)).thenReturn(Optional.of(r));
        when(mesaRep.findByRestaurantId(1L)).thenReturn(List.of(new Mesa()));
        when(userRep.findMeserosByRestaurantId(1L)).thenReturn(List.of(new User()));

        assertThrows(IllegalStateException.class, () -> saasPlanService.validarLimiteMesas(1L));
        assertThrows(IllegalStateException.class, () -> saasPlanService.validarLimiteMeseros(1L));
    }

    @Test
    @DisplayName("Debe reiniciar contador IA en nuevo mes y bloquear al alcanzar cuota")
    void testConsumirCuotaIa() {
        Restaurant r = new Restaurant();
        r.setId(1L);
        r.setMaxConsultasIaMes(2);
        r.setConsultasIaMesActual(2);
        r.setPeriodoIaActual("2020-01");

        when(restaurantRep.findById(1L)).thenReturn(Optional.of(r));
        when(restaurantRep.save(any(Restaurant.class))).thenAnswer(inv -> inv.getArgument(0));

        // Mes anterior -> se reinicia y consume 1/2
        SaasPlanService.UsoIaDTO uso1 = saasPlanService.consumirCuotaIa(1L);
        assertEquals(1, uso1.usadas());
        assertEquals(2, uso1.limite());
        assertEquals(YearMonth.now().toString(), uso1.periodo());

        // Segundo consumo -> 2/2
        SaasPlanService.UsoIaDTO uso2 = saasPlanService.consumirCuotaIa(1L);
        assertEquals(2, uso2.usadas());

        // Tercer consumo -> excede cuota
        assertThrows(SaasPlanService.CuotaIaExcedidaException.class, () -> saasPlanService.consumirCuotaIa(1L));
    }
}
