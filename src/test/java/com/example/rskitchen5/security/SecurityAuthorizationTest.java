package com.example.rskitchen5.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Rutas públicas como /landing deben ser accesibles anónimamente")
    void testPublicLandingAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/landing"))
                .andExpect(status().isOk())
                .andExpect(view().name("landing"));
    }

    @Test
    @DisplayName("Ruta /login debe ser accesible anónimamente")
    void testLoginPageAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("logis"));
    }

    @Test
    @DisplayName("Acceso no autenticado a /home debe redirigir a /login")
    void testUnauthenticatedHomeRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/home"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("Acceso no autenticado a /mesa debe redirigir a /login")
    void testUnauthenticatedMesaRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/mesa"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO puede acceder a /home")
    void testMeseroCanAccessHome() throws Exception {
        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(view().name("start"));
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO puede acceder a /mesa")
    void testMeseroCanAccessMesa() throws Exception {
        mockMvc.perform(get("/mesa"))
                .andExpect(status().isOk())
                .andExpect(view().name("mesa"));
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO NO puede acceder a /platillos (recibe 403 Forbidden)")
    void testMeseroForbiddenFromPlatillos() throws Exception {
        mockMvc.perform(get("/platillos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO NO puede acceder a /producto (recibe 403 Forbidden)")
    void testMeseroForbiddenFromProducto() throws Exception {
        mockMvc.perform(get("/producto"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN puede acceder a /platillos")
    void testAdminCanAccessPlatillos() throws Exception {
        mockMvc.perform(get("/platillos"))
                .andExpect(status().isOk())
                .andExpect(view().name("platillos"));
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN puede acceder a /producto")
    void testAdminCanAccessProducto() throws Exception {
        mockMvc.perform(get("/producto"))
                .andExpect(status().isOk())
                .andExpect(view().name("productos"));
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN puede acceder a /home")
    void testAdminCanAccessHome() throws Exception {
        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(view().name("start"));
    }

    @Test
    @WithMockUser(username = "creator@rskitchen.com", authorities = {"ROLE_CREATOR"})
    @DisplayName("Usuario con ROLE_CREATOR puede acceder a /admin/restaurantes")
    void testCreatorCanAccessRestaurantes() throws Exception {
        mockMvc.perform(get("/admin/restaurantes"))
                .andExpect(status().isOk())
                .andExpect(view().name("restaurantes"));
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN NO puede acceder a /admin/restaurantes (recibe 403 Forbidden)")
    void testAdminForbiddenFromRestaurantes() throws Exception {
        mockMvc.perform(get("/admin/restaurantes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Acceso no autenticado a /api/restaurantes debe retornar 401 Unauthorized")
    void testUnauthenticatedApiRestaurantesReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/restaurantes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO NO puede acceder a /configuracion (recibe 403 Forbidden)")
    void testMeseroForbiddenFromConfiguracion() throws Exception {
        mockMvc.perform(get("/configuracion"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN sin restaurante activo es redirigido desde /configuracion")
    void testAdminConfiguracionRedirectsWithoutTenant() throws Exception {
        mockMvc.perform(get("/configuracion"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO puede acceder a /cocina (KDS)")
    void testMeseroCanAccessCocina() throws Exception {
        mockMvc.perform(get("/cocina"))
                .andExpect(status().isOk())
                .andExpect(view().name("cocina"));
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN puede acceder a /cocina (KDS)")
    void testAdminCanAccessCocina() throws Exception {
        mockMvc.perform(get("/cocina"))
                .andExpect(status().isOk())
                .andExpect(view().name("cocina"));
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO NO puede acceder a /caja (recibe 403 Forbidden)")
    void testMeseroForbiddenFromCaja() throws Exception {
        mockMvc.perform(get("/caja"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN puede acceder a /caja")
    void testAdminCanAccessCaja() throws Exception {
        mockMvc.perform(get("/caja"))
                .andExpect(status().isOk())
                .andExpect(view().name("caja"));
    }

    @Test
    @DisplayName("Rutas de recuperación de contraseña deben ser públicas")
    void testPasswordResetRoutesArePublic() throws Exception {
        mockMvc.perform(get("/recuperar-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("recuperar-password"));
        mockMvc.perform(get("/restablecer-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("restablecer-password"));
    }

    @Test
    @DisplayName("Ruta /cuenta/password sin autenticar redirige a /login")
    void testChangePasswordRequiresAuth() throws Exception {
        mockMvc.perform(get("/cuenta/password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO puede acceder a /cuenta/password")
    void testMeseroCanAccessChangePassword() throws Exception {
        mockMvc.perform(get("/cuenta/password"))
                .andExpect(status().isOk())
                .andExpect(view().name("cambiar-password"));
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO NO puede emitir factura electrónica (403 Forbidden)")
    void testMeseroForbiddenFromEmitirElectronica() throws Exception {
        mockMvc.perform(post("/factura/emitir-electronica/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "mesero@rskitchen.com", authorities = {"ROLE_MESERO"})
    @DisplayName("Usuario con ROLE_MESERO NO puede acceder a /auditoria ni reasignar mesero (403 Forbidden)")
    void testMeseroForbiddenFromAuditoriaAndReasignar() throws Exception {
        mockMvc.perform(get("/auditoria"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/mesa/1/reasignar-mesero"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@rskitchen.com", authorities = {"ROLE_ADMIN"})
    @DisplayName("Usuario con ROLE_ADMIN puede acceder a /auditoria")
    void testAdminCanAccessAuditoria() throws Exception {
        mockMvc.perform(get("/auditoria"))
                .andExpect(status().isOk())
                .andExpect(view().name("auditoria"));
    }
}
