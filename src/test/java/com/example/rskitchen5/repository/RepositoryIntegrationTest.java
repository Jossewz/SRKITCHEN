package com.example.rskitchen5.repository;

import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Mesa;
import com.example.rskitchen5.Model.Producto;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Model.User;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Repository.MesaRep;
import com.example.rskitchen5.Repository.ProductoRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Repository.UserRep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RepositoryIntegrationTest {

    @Autowired
    private UserRep userRep;

    @Autowired
    private MesaRep mesaRep;

    @Autowired
    private ProductoRep productoRep;

    @Autowired
    private FacturaRep facturaRep;

    @Autowired
    private RestaurantRep restaurantRep;

    @Test
    @DisplayName("UserRep: Debe encontrar el usuario CREATOR inicial y filtrar meseros por restaurante")
    void testUserRepQueries() {
        Optional<User> creator = userRep.findByMail("creator@rskitchen.com");
        assertTrue(creator.isPresent());
        assertEquals("ROLE_CREATOR", creator.get().getRol());

        Restaurant restaurant = new Restaurant();
        restaurant.setNombre("Restaurante Test");
        restaurant.setCorreo("rest_test@rskitchen.com");
        restaurant.setContraseña("secret");
        restaurant.setActivo(true);
        Restaurant savedRest = restaurantRep.save(restaurant);

        User mesero = new User();
        mesero.setName("Mesero Test");
        mesero.setMail("mesero_test@rskitchen.com");
        mesero.setPassword("pass123");
        mesero.setRol("ROLE_MESERO");
        mesero.setRestaurantId(savedRest.getId());
        mesero.setActivo(true);
        userRep.save(mesero);

        Optional<User> encontrado = userRep.findByMail("mesero_test@rskitchen.com");
        assertTrue(encontrado.isPresent());
        assertEquals("ROLE_MESERO", encontrado.get().getRol());

        List<User> meseros = userRep.findAllMeseros();
        assertFalse(meseros.isEmpty());
        assertTrue(meseros.stream().anyMatch(u -> "mesero_test@rskitchen.com".equals(u.getMail())));

        List<User> meserosRestaurante = userRep.findMeserosByRestaurantId(savedRest.getId());
        assertEquals(1, meserosRestaurante.size());
        assertEquals("mesero_test@rskitchen.com", meserosRestaurante.get(0).getMail());
    }

    @Test
    @DisplayName("UserRep: Creación, consulta y eliminación segura con ID tipo String")
    void testUserRepCrudAndStringId() {
        User nuevo = new User();
        nuevo.setName("Tester Temporal");
        nuevo.setMail("temp_test@rskitchen.com");
        nuevo.setPassword("pass123");
        nuevo.setRol("ROLE_MESERO");
        User guardado = userRep.save(nuevo);

        assertNotNull(guardado.getId());
        String strId = String.valueOf(guardado.getId());

        assertTrue(userRep.existsById(strId));
        Optional<User> recuperado = userRep.findById(strId);
        assertTrue(recuperado.isPresent());
        assertEquals("Tester Temporal", recuperado.get().getName());

        userRep.deleteById(strId);
        assertFalse(userRep.existsById(strId));
    }

    @Test
    @DisplayName("MesaRep: Consultas de mesas libres, búsqueda por número, restaurante e ID seguro")
    void testMesaRepQueries() {
        Mesa mesa = new Mesa();
        mesa.setNum(1);
        mesa.setOcupado(false);
        mesa.setRestaurantId(1L);
        mesaRep.save(mesa);

        List<Mesa> libres = mesaRep.findByOcupadoFalse();
        assertFalse(libres.isEmpty(), "Deben existir mesas libres guardadas");

        List<Mesa> porRestaurante = mesaRep.findByRestaurantId(1L);
        assertFalse(porRestaurante.isEmpty());

        Optional<Mesa> mesa1 = mesaRep.findByNum(1);
        assertTrue(mesa1.isPresent());
        assertEquals(1, mesa1.get().getNum());

        String mesa1Id = mesa1.get().getId();
        Optional<Mesa> mesaPorStringId = mesaRep.findById(mesa1Id);
        assertTrue(mesaPorStringId.isPresent());
        assertEquals(1, mesaPorStringId.get().getNum());

        // ID no numérico debe retornar Optional.empty() sin lanzar excepción
        Optional<Mesa> invalida = mesaRep.findById("abc_invalido");
        assertTrue(invalida.isEmpty());
    }

    @Test
    @DisplayName("ProductoRep: Guardar producto, buscar por nombre y consultar por ID seguro")
    void testProductoRepCrud() {
        Producto prod = new Producto();
        prod.setName("Tomates Chonto Test");
        prod.setStock(25);
        Producto guardado = productoRep.save(prod);

        assertNotNull(guardado.getId());
        Optional<Producto> porNombre = productoRep.findByName("Tomates Chonto Test");
        assertTrue(porNombre.isPresent());
        assertEquals(25, porNombre.get().getStock());

        Optional<Producto> porId = productoRep.findById(guardado.getId());
        assertTrue(porId.isPresent());
    }

    @Test
    @DisplayName("FacturaRep: Guardar y consultar factura por ID numérico y String")
    void testFacturaRepCrud() {
        Factura f = new Factura();
        f.setMesaNum("3");
        f.setTotal(85000.0);
        f.setFecha(LocalDateTime.now());
        Factura guardada = facturaRep.save(f);

        assertNotNull(guardada.getId());
        Optional<Factura> encontrada = facturaRep.findById(guardada.getId());
        assertTrue(encontrada.isPresent());
        assertEquals(85000.0, encontrada.get().getTotal());
    }
}
