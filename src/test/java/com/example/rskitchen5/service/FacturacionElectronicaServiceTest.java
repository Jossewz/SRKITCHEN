package com.example.rskitchen5.service;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import com.example.rskitchen5.Service.FacturacionElectronicaService;
import com.example.rskitchen5.Service.SimuladoFacturacionElectronicaProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturacionElectronicaServiceTest {

    @Mock
    private FacturaRep facturaRep;

    @Mock
    private RestaurantRep restaurantRep;

    private FacturacionElectronicaService service;

    @BeforeEach
    void setUp() {
        service = new FacturacionElectronicaService();
        ReflectionTestUtils.setField(service, "facturaRep", facturaRep);
        ReflectionTestUtils.setField(service, "restaurantRep", restaurantRep);
        ReflectionTestUtils.setField(service, "providers", List.of(new SimuladoFacturacionElectronicaProvider()));
    }

    @Test
    @DisplayName("Debe emitir CUFE DIAN simulado para restaurante en Colombia")
    void testEmitirColombia() {
        Restaurant r = new Restaurant(1L, "Parrilla CO", "co@test.com", "x");
        r.setPais("CO");
        r.setIdentificacionFiscal("900123456-7");
        r.setFeHabilitada(true);
        r.setFeProveedor("SIMULADO");

        Factura f = new Factura();
        f.setIdLong(10L);
        f.setRestaurantId(1L);
        f.setNumeroFactura("POS-0001");
        f.setEstado(EstadoFacturaDTO.APROBADA);
        f.setFecha(LocalDateTime.of(2026, 12, 21, 14, 30));
        f.setSubtotal(new BigDecimal("100000.00"));
        f.setImpuestoMonto(new BigDecimal("8000.00"));
        f.setTotal(108000.0);

        when(restaurantRep.findById(1L)).thenReturn(Optional.of(r));
        when(facturaRep.findByIdAndRestaurantId("10", 1L)).thenReturn(Optional.of(f));
        when(facturaRep.save(any(Factura.class))).thenAnswer(inv -> inv.getArgument(0));

        Factura res = service.emitirFacturaElectronica("10", 1L);

        assertEquals("ACEPTADA", res.getFeEstado());
        assertNotNull(res.getFeCodigoUnico());
        assertTrue(res.getFeQrContenido().contains("dian.gov.co"));
        assertNotNull(res.getFeEnviadaEn());
    }

    @Test
    @DisplayName("Debe emitir huella VeriFactu simulada para restaurante en España")
    void testEmitirEspana() {
        Restaurant r = new Restaurant(2L, "Tasca ES", "es@test.com", "x");
        r.setPais("ES");
        r.setIdentificacionFiscal("B12345678");
        r.setFeHabilitada(true);
        r.setFeProveedor("SIMULADO");

        Factura f = new Factura();
        f.setIdLong(20L);
        f.setRestaurantId(2L);
        f.setNumeroFactura("FS-0001");
        f.setEstado(EstadoFacturaDTO.APROBADA);
        f.setFecha(LocalDateTime.of(2026, 12, 21, 14, 30));
        f.setSubtotal(new BigDecimal("50.00"));
        f.setImpuestoMonto(new BigDecimal("5.00"));
        f.setTotal(55.0);

        when(restaurantRep.findById(2L)).thenReturn(Optional.of(r));
        when(facturaRep.findByIdAndRestaurantId("20", 2L)).thenReturn(Optional.of(f));
        when(facturaRep.save(any(Factura.class))).thenAnswer(inv -> inv.getArgument(0));

        Factura res = service.emitirFacturaElectronica("20", 2L);

        assertEquals("ACEPTADA", res.getFeEstado());
        assertNotNull(res.getFeCodigoUnico());
        assertTrue(res.getFeQrContenido().contains("aeat.es"));
    }

    @Test
    @DisplayName("Debe impedir emitir factura si FE está deshabilitada o factura no está APROBADA")
    void testEmitirValidaciones() {
        Restaurant r = new Restaurant(1L, "Demo", "d@test.com", "x");
        r.setFeHabilitada(false);
        when(restaurantRep.findById(1L)).thenReturn(Optional.of(r));

        assertThrows(IllegalStateException.class, () -> service.emitirFacturaElectronica("10", 1L));

        r.setFeHabilitada(true);
        Factura pendiente = new Factura();
        pendiente.setEstado(EstadoFacturaDTO.PENDIENTE);
        when(facturaRep.findByIdAndRestaurantId("10", 1L)).thenReturn(Optional.of(pendiente));

        assertThrows(IllegalStateException.class, () -> service.emitirFacturaElectronica("10", 1L));
    }
}
