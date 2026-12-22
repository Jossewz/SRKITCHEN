package com.example.rskitchen5.controller;

import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Security.UserPrincipal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MesaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestaurantRep restaurantRep;

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("GET /mesa debe retornar la vista 'mesa' con lista de mesas y modelos")
    void testMostrarVistaMesa() throws Exception {
        mockMvc.perform(get("/mesa"))
                .andExpect(status().isOk())
                .andExpect(view().name("mesa"))
                .andExpect(model().attributeExists("listar"))
                .andExpect(model().attributeExists("nuevaMesa"))
                .andExpect(model().attributeExists("nombresMeseros"))
                .andExpect(model().attributeExists("pedidosPorMesa"));
    }

    @Test
    @DisplayName("POST /mesa/crear debe crear la mesa y redirigir a /mesa cuando hay restaurante activo")
    void testCrearMesa() throws Exception {
        Restaurant restaurant = restaurantRep.findByCorreo("mesa-test@rskitchen.com")
                .orElseGet(() -> restaurantRep.save(new Restaurant(null, "Mesa Test", "mesa-test@rskitchen.com", "hashed")));

        UserPrincipal adminPrincipal = new UserPrincipal(
                "admin@rskitchen.com",
                "",
                "ADMIN",
                restaurant.getId(),
                "Admin Demo",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );

        mockMvc.perform(post("/mesa/crear")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("num", "99")
                        .param("ocupado", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mesa"))
                .andExpect(flash().attributeExists("mensajeExito"));
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("POST /mesa/crear sin restaurante activo debe redirigir con mensajeError")
    void testCrearMesaSinRestauranteMuestraError() throws Exception {
        mockMvc.perform(post("/mesa/crear")
                        .with(csrf())
                        .param("num", "100")
                        .param("ocupado", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mesa"))
                .andExpect(flash().attributeExists("mensajeError"));
    }
}
