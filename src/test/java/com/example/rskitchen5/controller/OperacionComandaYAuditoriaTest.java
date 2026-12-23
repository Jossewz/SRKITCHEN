package com.example.rskitchen5.controller;

import com.example.rskitchen5.DTO.EstadoPedidoDTO;
import com.example.rskitchen5.Model.*;
import com.example.rskitchen5.Repository.*;
import com.example.rskitchen5.Security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Integración — Comanda desde Mesas, Buscador Async, Cancelación Opción A y Auditoría")
class OperacionComandaYAuditoriaTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RestaurantRep restaurantRep;
    @Autowired private UserRep userRep;
    @Autowired private MesaRep mesaRep;
    @Autowired private PlatilloRep platilloRep;
    @Autowired private PedidoRep pedidoRep;
    @Autowired private FacturaRep facturaRep;
    @Autowired private AuditLogRep auditLogRep;

    private Restaurant rest;
    private User mesero1;
    private User mesero2;
    private Mesa mesa;
    private Platillo platillo;
    private UserPrincipal adminPrincipal;
    private UserPrincipal meseroPrincipal;

    @BeforeEach
    void setUp() {
        auditLogRep.deleteAll();
        facturaRep.deleteAll();
        pedidoRep.deleteAll();
        mesaRep.deleteAll();
        platilloRep.deleteAll();

        rest = restaurantRep.findByCorreo("ops-test@rskitchen.com")
                .orElseGet(() -> restaurantRep.save(new Restaurant(null, "Ops Rest", "ops-test@rskitchen.com", "hash")));

        mesero1 = userRep.findByMail("m1.ops@rskitchen.com").orElseGet(() -> {
            User u = new User();
            u.setName("Mesero Uno");
            u.setMail("m1.ops@rskitchen.com");
            u.setPassword("hash");
            u.setRol("ROLE_MESERO");
            u.setRestaurantId(rest.getId());
            u.setActivo(true);
            return userRep.save(u);
        });

        mesero2 = userRep.findByMail("m2.ops@rskitchen.com").orElseGet(() -> {
            User u = new User();
            u.setName("Mesero Dos");
            u.setMail("m2.ops@rskitchen.com");
            u.setPassword("hash");
            u.setRol("ROLE_MESERO");
            u.setRestaurantId(rest.getId());
            u.setActivo(true);
            return userRep.save(u);
        });

        mesa = new Mesa();
        mesa.setNum(7);
        mesa.setOcupado(false);
        mesa.setPedidosId(new ArrayList<>());
        mesa.setRestaurantId(rest.getId());
        mesa = mesaRep.save(mesa);

        platillo = new Platillo("Plato Fuerte", "", null, "Bandeja Paisa", 35000.0);
        platillo.setRestaurantId(rest.getId());
        platillo = platilloRep.save(platillo);

        adminPrincipal = new UserPrincipal(
                rest.getCorreo(), "", "ADMIN", rest.getId(), rest.getNombre(),
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        meseroPrincipal = new UserPrincipal(
                mesero1.getMail(), "", "MESERO", rest.getId(), mesero1.getName(),
                List.of(new SimpleGrantedAuthority("ROLE_MESERO")));
    }

    @Test
    @DisplayName("GET /api/platillos/buscar debe filtrar por nombre dentro del restaurante activo")
    void testBuscarPlatillosAsync() throws Exception {
        mockMvc.perform(get("/api/platillos/buscar")
                        .param("q", "bandeja")
                        .with(user(meseroPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Bandeja Paisa")))
                .andExpect(jsonPath("$[0].disponible", is(true)));
    }

    @Test
    @DisplayName("Mesero al tomar comanda se asigna automáticamente sin poder suplantar a otro mesero")
    void testComandaAsignaMeseroAutomaticamente() throws Exception {
        mockMvc.perform(post("/mesa/" + mesa.getId() + "/comanda")
                        .with(user(meseroPrincipal))
                        .with(csrf())
                        .param("meseroId", String.valueOf(mesero2.getId())) // intento de suplantación
                        .param("platilloIds", String.valueOf(platillo.getIdLong()))
                        .param("cantidades", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mesa"))
                .andExpect(flash().attributeExists("mensajeExito"));

        Mesa updatedMesa = mesaRep.findById(mesa.getId()).orElseThrow();
        assertTrue(updatedMesa.isOcupado());
        assertEquals(String.valueOf(mesero1.getId()), updatedMesa.getMeseroId());
        assertEquals(1, updatedMesa.getPedidosId().size());

        Pedido creado = pedidoRep.findById(updatedMesa.getPedidosId().get(0)).orElseThrow();
        assertEquals("Mesero Uno", creado.getMeseroName());
        assertEquals(70000.0, creado.getTotal(), 0.01);
    }

    @Test
    @DisplayName("Admin puede reasignar mesero con motivo y queda registrado en audit_logs")
    void testReasignarMeseroConAuditoria() throws Exception {
        // Primero tomar comanda con mesero1
        mockMvc.perform(post("/mesa/" + mesa.getId() + "/comanda")
                        .with(user(meseroPrincipal))
                        .with(csrf())
                        .param("platilloIds", String.valueOf(platillo.getIdLong()))
                        .param("cantidades", "1"))
                .andExpect(status().is3xxRedirection());

        // Admin reasigna a mesero2
        mockMvc.perform(post("/mesa/" + mesa.getId() + "/reasignar-mesero")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("nuevoMeseroId", String.valueOf(mesero2.getId()))
                        .param("motivo", "Cambio de turno noche"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeExito"));

        Mesa reasignada = mesaRep.findById(mesa.getId()).orElseThrow();
        assertEquals(String.valueOf(mesero2.getId()), reasignada.getMeseroId());

        List<AuditLog> logs = auditLogRep.findByRestaurantIdOrderByFechaDesc(rest.getId());
        assertFalse(logs.isEmpty());
        assertEquals("REASIGNAR_MESERO", logs.get(0).getAccion());
        assertEquals("Mesero Uno", logs.get(0).getValorAnterior());
        assertEquals("Mesero Dos", logs.get(0).getValorNuevo());
        assertEquals("Cambio de turno noche", logs.get(0).getMotivo());
    }

    @Test
    @DisplayName("Opción A: Mesero cancela en PENDIENTE, bloqueado en EN_PREPARACION, Admin sí puede en EN_PREPARACION")
    void testCancelarMesaOpcionA() throws Exception {
        // 1. Crear comanda (estado PENDIENTE)
        mockMvc.perform(post("/mesa/" + mesa.getId() + "/comanda")
                        .with(user(meseroPrincipal))
                        .with(csrf())
                        .param("platilloIds", String.valueOf(platillo.getIdLong()))
                        .param("cantidades", "1"))
                .andExpect(status().is3xxRedirection());

        // Pasar pedido a EN_PREPARACION
        Mesa m1 = mesaRep.findById(mesa.getId()).orElseThrow();
        Pedido p = pedidoRep.findById(m1.getPedidosId().get(0)).orElseThrow();
        p.setEstadoPedido(EstadoPedidoDTO.EN_PREPARACION);
        pedidoRep.save(p);

        // 2. Mesero intenta cancelar en EN_PREPARACION -> rechazado
        mockMvc.perform(post("/mesa/" + mesa.getId() + "/cancelar")
                        .with(user(meseroPrincipal))
                        .with(csrf())
                        .param("motivo", "Error mesero"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeError"));

        assertTrue(mesaRep.findById(mesa.getId()).orElseThrow().isOcupado());

        // 3. Admin cancela en EN_PREPARACION -> aceptado + auditoría
        mockMvc.perform(post("/mesa/" + mesa.getId() + "/cancelar")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("motivo", "Cliente se retiró por emergencia"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeExito"));

        Mesa liberada = mesaRep.findById(mesa.getId()).orElseThrow();
        assertFalse(liberada.isOcupado());
        assertTrue(liberada.getPedidosId().isEmpty());

        Pedido anulado = pedidoRep.findById(p.getId()).orElseThrow();
        assertEquals(EstadoPedidoDTO.ANULADO, anulado.getEstadoPedido());

        List<AuditLog> logs = auditLogRep.findByRestaurantIdOrderByFechaDesc(rest.getId());
        assertTrue(logs.stream().anyMatch(l -> "CANCELAR_MESA".equals(l.getAccion())));
    }

    @Test
    @DisplayName("Al generar factura de una mesa, sus pedidos activos pasan a ENTREGADO y no quedan en PENDIENTE")
    void testGenerarFacturaMarcaPedidosComoEntregados() throws Exception {
        mockMvc.perform(post("/mesa/" + mesa.getId() + "/comanda")
                        .with(user(meseroPrincipal))
                        .with(csrf())
                        .param("platilloIds", String.valueOf(platillo.getIdLong()))
                        .param("cantidades", "2"))
                .andExpect(status().is3xxRedirection());

        Mesa ocupada = mesaRep.findById(mesa.getId()).orElseThrow();
        String pedidoId = ocupada.getPedidosId().get(0);

        mockMvc.perform(post("/mesa/" + mesa.getId() + "/generar-factura")
                        .with(user(adminPrincipal))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mesa"))
                .andExpect(flash().attributeExists("mensajeExito"));

        Mesa liberada = mesaRep.findById(mesa.getId()).orElseThrow();
        assertFalse(liberada.isOcupado());
        assertTrue(liberada.getPedidosId().isEmpty());

        Pedido facturado = pedidoRep.findById(pedidoId).orElseThrow();
        assertEquals(EstadoPedidoDTO.ENTREGADO, facturado.getEstadoPedido());
    }
}
