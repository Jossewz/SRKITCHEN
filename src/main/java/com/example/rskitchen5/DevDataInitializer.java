package com.example.rskitchen5;

import com.example.rskitchen5.Model.Mesa;
import com.example.rskitchen5.Model.Platillo;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Model.User;
import com.example.rskitchen5.Repository.MesaRep;
import com.example.rskitchen5.Repository.PlatilloRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Repository.UserRep;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Inicializador de datos de demostración exclusivo para el perfil {@code dev}.
 * Crea un restaurante demo, un mesero, mesas y un menú inicial aislados por {@code restaurantId}.
 */
@Component
@Profile("dev")
public class DevDataInitializer implements CommandLineRunner {

    @Autowired
    private RestaurantRep restaurantRep;

    @Autowired
    private UserRep userRep;

    @Autowired
    private MesaRep mesaRep;

    @Autowired
    private PlatilloRep platilloRep;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Restaurant demoRestaurant = restaurantRep.findByCorreo("demo@rskitchen.com")
                .orElseGet(() -> {
                    Restaurant r = new Restaurant();
                    r.setNombre("Restaurante Demo");
                    r.setCorreo("demo@rskitchen.com");
                    r.setContraseña(passwordEncoder.encode("demo123"));
                    r.setActivo(true);
                    r.setPais("CO");
                    r.setRazonSocial("Restaurante Demo S.A.S.");
                    r.setEtiquetaIdFiscal("NIT");
                    r.setIdentificacionFiscal("900.456.789-1");
                    r.setDireccion("Calle 85 # 15-30");
                    r.setCiudad("Bogotá D.C.");
                    r.setTelefono("+57 601 555 0199");
                    r.setRegimenFiscal("Impuesto Nacional al Consumo (INC)");
                    r.setMoneda("COP");
                    r.setSimboloMoneda("$");
                    r.setImpuestoTipo("INC");
                    r.setImpuestoPorcentaje(new java.math.BigDecimal("8.00"));
                    r.setPrecioIncluyeImpuesto(true);
                    r.setPropinaSugeridaPorcentaje(new java.math.BigDecimal("10.00"));
                    r.setPrefijoFactura("POS-");
                    r.setConsecutivoFactura(1L);
                    r.setTituloDocumento("Comprobante de Consumo / POS");
                    r.setPieLegal("Gracias por su visita. La propina es voluntaria (Ley 1935 de 2018).");
                    return restaurantRep.save(r);
                });

        Long restaurantId = demoRestaurant.getId();

        if (userRep.findByMail("mesero.demo@rskitchen.com").isEmpty()) {
            User mesero = new User();
            mesero.setName("Carlos Mesero Demo");
            mesero.setMail("mesero.demo@rskitchen.com");
            mesero.setPassword(passwordEncoder.encode("mesero123"));
            mesero.setRol("ROLE_MESERO");
            mesero.setId_mesero("MES001");
            mesero.setRestaurantId(restaurantId);
            mesero.setActivo(true);
            userRep.save(mesero);
        }

        if (mesaRep.findByRestaurantId(restaurantId).isEmpty()) {
            for (int i = 1; i <= 6; i++) {
                Mesa mesa = new Mesa();
                mesa.setNum(i);
                mesa.setOcupado(false);
                mesa.setPedidosId(new ArrayList<>());
                mesa.setRestaurantId(restaurantId);
                mesaRep.save(mesa);
            }
        }

        if (platilloRep.findByRestaurantId(restaurantId).isEmpty()) {
            List<Platillo> menuDemo = List.of(
                    new Platillo("Plato Fuerte", "", null, "Hamburguesa Clásica", 25000.0),
                    new Platillo("Plato Fuerte", "", null, "Pizza Margarita Artesanal", 32000.0),
                    new Platillo("Plato Fuerte", "", null, "Costillas BBQ", 42000.0),
                    new Platillo("Plato Sencillo", "", null, "Papas a la Francesa", 12000.0),
                    new Platillo("Plato Sencillo", "", null, "Ensalada César", 18000.0),
                    new Platillo("Bebida", "", null, "Limonada Natural", 8000.0),
                    new Platillo("Bebida", "", null, "Cerveza Artesanal", 14000.0)
            );
            menuDemo.forEach(p -> {
                p.setRestaurantId(restaurantId);
                platilloRep.save(p);
            });
        }
    }
}
