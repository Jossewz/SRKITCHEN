package com.example.rskitchen5.security;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.*;
import com.example.rskitchen5.Repository.*;
import com.example.rskitchen5.Security.UserPrincipal;
import com.example.rskitchen5.Service.ChatbotService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("Seguridad Multi-Tenant (Aislamiento IDOR + HttpOnly Cookie)")
class MultiTenantIsolationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RestaurantRep restaurantRep;
    @Autowired private MesaRep mesaRep;
    @Autowired private PedidoRep pedidoRep;
    @Autowired private FacturaRep facturaRep;
    @Autowired private ProductoRep productoRep;
    @Autowired private PlatilloRep platilloRep;
    @Autowired private ForoRep foroRep;
    @Autowired private PagoRep pagoRep;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ChatbotService chatbotService;

    private Restaurant restA;
    private Restaurant restB;
    private UserPrincipal adminA;
    private UserPrincipal adminB;
    private UserPrincipal meseroA;

    private Mesa mesaA;
    private Pedido pedidoA;
    private Factura facturaA;
    private Producto productoA;
    private Platillo platilloA;
    private Foro foroA;

    @BeforeEach
    void setUp() {
        restA = new Restaurant();
        restA.setNombre("Restaurante Alfa");
        restA.setCorreo("alfa@test.com");
        restA.setContraseña(passwordEncoder.encode("secretA"));
        restA.setActivo(true);
        restA = restaurantRep.save(restA);

        restB = new Restaurant();
        restB.setNombre("Restaurante Beta");
        restB.setCorreo("beta@test.com");
        restB.setContraseña(passwordEncoder.encode("secretB"));
        restB.setActivo(true);
        restB = restaurantRep.save(restB);

        adminA = new UserPrincipal("alfa@test.com", "", "ADMIN", restA.getId(), "Alfa",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        adminB = new UserPrincipal("beta@test.com", "", "ADMIN", restB.getId(), "Beta",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        meseroA = new UserPrincipal("mesero.alfa@test.com", "", "MESERO", restA.getId(), "Mesero Alfa",
                List.of(new SimpleGrantedAuthority("ROLE_MESERO")));

        mesaA = new Mesa();
        mesaA.setNum(7);
        mesaA.setOcupado(true);
        mesaA.setRestaurantId(restA.getId());
        mesaA = mesaRep.save(mesaA);

        pedidoA = new Pedido();
        pedidoA.setMesaId(mesaA.getId());
        pedidoA.setMesaNum(mesaA.getNum());
        pedidoA.setTotal(50000.0);
        pedidoA.setPagado(false);
        pedidoA.setRestaurantId(restA.getId());
        pedidoA = pedidoRep.save(pedidoA);

        mesaA.getPedidosId().add(pedidoA.getId());
        mesaA = mesaRep.save(mesaA);

        facturaA = new Factura();
        facturaA.setPedidoId(pedidoA.getId());
        facturaA.setMesaNum(String.valueOf(mesaA.getNum()));
        facturaA.setTotal(50000.0);
        facturaA.setPagada(false);
        facturaA.setEstado(EstadoFacturaDTO.PENDIENTE);
        facturaA.setRestaurantId(restA.getId());
        facturaA = facturaRep.save(facturaA);

        productoA = new Producto();
        productoA.setName("Trufa Negra Exclusiva");
        productoA.setUMedida("g");
        productoA.setCant("g");
        productoA.setStock(20);
        productoA.setPrice(100.0);
        productoA.setActivo(true);
        productoA.setRestaurantId(restA.getId());
        productoA = productoRep.save(productoA);

        platilloA = new Platillo();
        platilloA.setName("Risotto Alfa");
        platilloA.setPrice(45000.0);
        platilloA.setRestaurantId(restA.getId());
        platilloA = platilloRep.save(platilloA);

        foroA = new Foro("Chef Alfa", "Nota privada secreta de Alfa", LocalDateTime.now());
        foroA.setRestaurantId(restA.getId());
        foroA = foroRep.save(foroA);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Restaurante B recibe 404 al intentar ver, imprimir o pagar factura de Restaurante A")
    void testFacturaYPagoIsolation() throws Exception {
        mockMvc.perform(get("/factura/imprimir/" + facturaA.getId()).with(user(adminB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/factura/detalle/" + facturaA.getId()).with(user(adminB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/pagos/nuevo/" + facturaA.getId()).with(user(adminB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/pagos/procesar")
                        .with(user(adminB))
                        .with(csrf())
                        .param("facturaId", facturaA.getId())
                        .param("metodo", "EFECTIVO")
                        .param("monto", "50000"))
                .andExpect(status().isNotFound());

        Factura check = facturaRep.findById(facturaA.getId()).orElseThrow();
        assertFalse(check.isPagada());
        assertEquals(EstadoFacturaDTO.PENDIENTE, check.getEstado());
        assertTrue(pagoRep.findByRestaurantId(restB.getId()).isEmpty());
    }

    @Test
    @DisplayName("Restaurante B no puede facturar mesa de Restaurante A")
    void testMesaGenerarFacturaIsolation() throws Exception {
        mockMvc.perform(post("/mesa/" + mesaA.getId() + "/generar-factura")
                        .with(user(adminB))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mesa"))
                .andExpect(flash().attributeExists("mensajeError"));

        Mesa check = mesaRep.findById(mesaA.getId()).orElseThrow();
        assertTrue(check.isOcupado());
        assertFalse(check.getPedidosId().isEmpty());
    }

    @Test
    @DisplayName("Restaurante B no puede editar, actualizar, desactivar, alternar ni eliminar producto de Restaurante A")
    void testProductoIsolation() throws Exception {
        mockMvc.perform(get("/producto/editar/" + productoA.getId()).with(user(adminB)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeError"));

        mockMvc.perform(post("/producto/actualizar")
                        .with(user(adminB))
                        .with(csrf())
                        .param("id", productoA.getId())
                        .param("name", "Hackeado")
                        .param("stock", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeError"));

        mockMvc.perform(post("/producto/desactivar/" + productoA.getId())
                        .with(user(adminB))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeError"));

        mockMvc.perform(post("/producto/" + productoA.getId() + "/toggle-estado")
                        .with(user(adminB))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeError"));

        mockMvc.perform(get("/producto/eliminar/" + productoA.getId())
                        .with(user(adminB)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeError"));

        Producto check = productoRep.findById(productoA.getId()).orElseThrow();
        assertEquals("Trufa Negra Exclusiva", check.getName());
        assertEquals(20, check.getStock());
        assertTrue(check.isActivo());
        assertEquals(restA.getId(), check.getRestaurantId());
    }

    @Test
    @DisplayName("Restaurante B no puede editar ni eliminar platillo de Restaurante A")
    void testPlatilloIsolation() throws Exception {
        mockMvc.perform(get("/platillos/editar/" + platilloA.getId()).with(user(adminB)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/platillos?error=edit"));

        mockMvc.perform(post("/platillos/editar/" + platilloA.getId())
                        .with(user(adminB))
                        .with(csrf())
                        .param("name", "Robado")
                        .param("price", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/platillos?error=notfound"));

        mockMvc.perform(post("/platillos/eliminar/" + platilloA.getId())
                        .with(user(adminB))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/platillos?error=notfound"));

        Platillo check = platilloRep.findById(platilloA.getId()).orElseThrow();
        assertEquals("Risotto Alfa", check.getName());
        assertEquals(restA.getId(), check.getRestaurantId());
    }

    @Test
    @DisplayName("Restaurante B no puede ver detalle ni eliminar pedido de Restaurante A")
    void testPedidoIsolation() throws Exception {
        mockMvc.perform(get("/pedidos/detalle/" + pedidoA.getId()).with(user(adminB)))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/pedidos/eliminar/" + pedidoA.getId()).with(user(adminB)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));

        assertTrue(pedidoRep.findById(pedidoA.getId()).isPresent());
    }

    @Test
    @DisplayName("Foro de Restaurante B no expone comentarios de Restaurante A")
    void testForoIsolation() throws Exception {
        mockMvc.perform(get("/foro").with(user(adminB)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Nota privada secreta de Alfa"))));

        mockMvc.perform(get("/foro").with(user(adminA)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nota privada secreta de Alfa")));
    }

    @Test
    @DisplayName("ChatbotService aísla por restaurante y bloquea borrado a meseros")
    void testChatbotIsolationAndRoleGuard() {
        // Admin B intenta borrar mesa 7 (solo existe en Alfa) y platillo Risotto Alfa
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(adminB, null, adminB.getAuthorities()));
        String respMesa = chatbotService.askQuestion("elimina la mesa 7");
        String respPlatillo = chatbotService.askQuestion("elimina platillo nombre=Risotto Alfa");

        assertTrue(mesaRep.findById(mesaA.getId()).isPresent(), "Mesa A no debe ser borrada por Admin B: " + respMesa);
        assertTrue(platilloRep.findById(platilloA.getId()).isPresent(), "Platillo A no debe ser borrado por Admin B: " + respPlatillo);

        // Mesero A intenta borrar su propia mesa y platillo
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(meseroA, null, meseroA.getAuthorities()));
        String deniedMesa = chatbotService.askQuestion("elimina la mesa 7");
        String deniedPlatillo = chatbotService.askQuestion("elimina platillo nombre=Risotto Alfa");

        assertTrue(deniedMesa.contains("administrador"));
        assertTrue(deniedPlatillo.contains("administrador"));
        assertTrue(mesaRep.findById(mesaA.getId()).isPresent());
        assertTrue(platilloRep.findById(platilloA.getId()).isPresent());
    }

    @Test
    @DisplayName("Login emite cookie HttpOnly y logout la limpia con Max-Age=0")
    void testLoginAndLogoutCookies() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mail\":\"alfa@test.com\",\"password\":\"secretA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String loginCookie = loginResult.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(loginCookie);
        assertTrue(loginCookie.contains("rskitchen_jwt="));
        assertTrue(loginCookie.toLowerCase().contains("httponly"));

        MvcResult logoutResult = mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andReturn();

        String logoutCookie = logoutResult.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(logoutCookie);
        assertTrue(logoutCookie.contains("rskitchen_jwt="));
        assertTrue(logoutCookie.contains("Max-Age=0"));
        assertTrue(logoutCookie.toLowerCase().contains("httponly"));
    }
}
