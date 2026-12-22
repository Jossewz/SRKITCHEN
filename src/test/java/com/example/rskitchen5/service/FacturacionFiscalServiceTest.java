package com.example.rskitchen5.service;

import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.ItemPedido;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Service.FacturacionFiscalService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("FacturacionFiscalService - Cálculos CO / ES, consecutivos e inmutabilidad")
class FacturacionFiscalServiceTest {

    @Mock
    private RestaurantRep restaurantRep;

    @InjectMocks
    private FacturacionFiscalService service;

    @Test
    @DisplayName("Colombia INC 8% incluido: 50.000 -> base 46.296,30 + INC 3.703,70 = 50.000,00")
    void testColombiaIncIncluido() {
        when(restaurantRep.save(any(Restaurant.class))).thenAnswer(inv -> inv.getArgument(0));
        Restaurant co = new Restaurant(1L, "Parrilla Bogota", "co@test.com", "hash");
        co.setPais("CO");
        co.setImpuestoTipo("INC");
        co.setImpuestoPorcentaje(new BigDecimal("8.00"));
        co.setPrecioIncluyeImpuesto(true);
        co.setPrefijoFactura("POS-");
        co.setConsecutivoFactura(1L);

        ItemPedido item = new ItemPedido();
        item.setName("Hamburguesa");
        item.setPrice(25000.0);
        item.setUnidades(2);

        Factura factura = new Factura();
        service.emitirFacturaParaRestaurante(factura, co, List.of(item));

        assertEquals("POS-0001", factura.getNumeroFactura());
        assertEquals(2L, co.getConsecutivoFactura());
        assertEquals(new BigDecimal("46296.30"), factura.getSubtotal());
        assertEquals(new BigDecimal("3703.70"), factura.getImpuestoMonto());
        assertEquals(50000.00, factura.getTotal(), 0.001);
        assertEquals("Parrilla Bogota", factura.getRestauranteNombre());
        assertEquals("Consumidor Final", factura.getClienteNombre());
    }

    @Test
    @DisplayName("Colombia IVA 19% adicional: 100.000 -> base 100.000,00 + IVA 19.000,00 = 119.000,00")
    void testColombiaIvaAdicional() {
        when(restaurantRep.save(any(Restaurant.class))).thenAnswer(inv -> inv.getArgument(0));
        Restaurant co = new Restaurant(2L, "Restaurante IVA", "iva@test.com", "hash");
        co.setImpuestoTipo("IVA");
        co.setImpuestoPorcentaje(new BigDecimal("19.00"));
        co.setPrecioIncluyeImpuesto(false);
        co.setPrefijoFactura("FAC-");
        co.setConsecutivoFactura(10L);

        ItemPedido item = new ItemPedido();
        item.setName("Evento");
        item.setPrice(100000.0);
        item.setUnidades(1);

        Factura factura = new Factura();
        service.emitirFacturaParaRestaurante(factura, co, List.of(item));

        assertEquals("FAC-0010", factura.getNumeroFactura());
        assertEquals(new BigDecimal("100000.00"), factura.getSubtotal());
        assertEquals(new BigDecimal("19000.00"), factura.getImpuestoMonto());
        assertEquals(119000.00, factura.getTotal(), 0.001);
    }

    @Test
    @DisplayName("España IVA Hostelería 10% incluido: 22,00€ -> base 20,00 + IVA 2,00 = 22,00")
    void testEspanaIva10Incluido() {
        when(restaurantRep.save(any(Restaurant.class))).thenAnswer(inv -> inv.getArgument(0));
        Restaurant es = new Restaurant(3L, "Tapas Madrid", "es@test.com", "hash");
        es.setPais("ES");
        es.setEtiquetaIdFiscal("NIF/CIF");
        es.setIdentificacionFiscal("B87654321");
        es.setMoneda("EUR");
        es.setSimboloMoneda("€");
        es.setImpuestoTipo("IVA");
        es.setImpuestoPorcentaje(new BigDecimal("10.00"));
        es.setPrecioIncluyeImpuesto(true);
        es.setPrefijoFactura("FS-");
        es.setConsecutivoFactura(1L);
        es.setTituloDocumento("Factura Simplificada");

        ItemPedido item = new ItemPedido();
        item.setName("Paella");
        item.setPrice(22.0);
        item.setUnidades(1);

        Factura factura = new Factura();
        service.emitirFacturaParaRestaurante(factura, es, List.of(item));

        assertEquals("FS-0001", factura.getNumeroFactura());
        assertEquals("EUR", factura.getRestauranteMoneda());
        assertEquals("€", factura.getRestauranteSimboloMoneda());
        assertEquals("NIF/CIF", factura.getRestauranteEtiquetaIdFiscal());
        assertEquals("B87654321", factura.getRestauranteIdFiscal());
        assertEquals("Factura Simplificada", factura.getTituloDocumento());
        assertEquals(new BigDecimal("20.00"), factura.getSubtotal());
        assertEquals(new BigDecimal("2.00"), factura.getImpuestoMonto());
        assertEquals(22.00, factura.getTotal(), 0.001);

        // Inmutabilidad del snapshot si el restaurante cambia luego
        es.setNombre("Otro Nombre");
        es.setImpuestoPorcentaje(new BigDecimal("21.00"));
        assertEquals("Tapas Madrid", factura.getRestauranteNombre());
        assertEquals(new BigDecimal("10.00"), factura.getImpuestoPorcentaje());
    }

    @Test
    @DisplayName("Liquidación con descuento, propina voluntaria y cambio")
    void testLiquidacionDescuentoPropinaCambio() {
        Factura factura = new Factura();
        ItemPedido item = new ItemPedido();
        item.setName("Menú");
        item.setPrice(50000.0);
        item.setUnidades(1);
        factura.setItems(List.of(item));
        factura.setImpuestoTipo("EXENTO");
        factura.setImpuestoPorcentaje(BigDecimal.ZERO);
        factura.setImpuestoIncluido(true);

        BigDecimal total = service.liquidarPagoFactura(
                factura,
                new BigDecimal("5000.00"),
                new BigDecimal("4500.00"),
                new BigDecimal("60000.00"),
                "Efectivo",
                "Ana Pérez",
                "123456789",
                "ana@test.com"
        );

        assertEquals(new BigDecimal("49500.00"), total);
        assertEquals(new BigDecimal("45000.00"), factura.getSubtotal());
        assertEquals(new BigDecimal("5000.00"), factura.getDescuento());
        assertEquals(new BigDecimal("4500.00"), factura.getPropina());
        assertEquals(new BigDecimal("10500.00"), factura.getCambio());
        assertEquals("Ana Pérez", factura.getClienteNombre());
    }
}
