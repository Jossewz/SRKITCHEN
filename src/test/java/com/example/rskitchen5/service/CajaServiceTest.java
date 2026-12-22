package com.example.rskitchen5.service;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.CierreCaja;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Repository.CierreCajaRep;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Service.CajaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CajaService - Apertura, resumen por método de pago y arqueo")
class CajaServiceTest {

    @Mock
    private CierreCajaRep cierreCajaRep;

    @Mock
    private FacturaRep facturaRep;

    @InjectMocks
    private CajaService cajaService;

    @Test
    @DisplayName("abrirCaja crea turno ABIERTA y bloquea duplicados")
    void testAbrirCajaYDuplicado() {
        when(cierreCajaRep.findFirstByRestaurantIdAndEstadoOrderByFechaAperturaDesc(1L, "ABIERTA"))
                .thenReturn(Optional.empty());
        when(cierreCajaRep.save(any(CierreCaja.class))).thenAnswer(inv -> inv.getArgument(0));

        CierreCaja caja = cajaService.abrirCaja(1L, new BigDecimal("100000"), "admin@test.com");
        assertEquals("ABIERTA", caja.getEstado());
        assertEquals(new BigDecimal("100000.00"), caja.getMontoInicial());
        assertEquals(new BigDecimal("100000.00"), caja.getEfectivoEsperado());

        when(cierreCajaRep.findFirstByRestaurantIdAndEstadoOrderByFechaAperturaDesc(1L, "ABIERTA"))
                .thenReturn(Optional.of(caja));
        assertThrows(IllegalStateException.class,
                () -> cajaService.abrirCaja(1L, BigDecimal.ZERO, "admin@test.com"));
    }

    @Test
    @DisplayName("cerrarCaja agrupa por método, excluye ANULADA y calcula diferencia exacta")
    void testCerrarCajaConResumenExacto() {
        CierreCaja abierta = new CierreCaja();
        abierta.setRestaurantId(1L);
        abierta.setEstado("ABIERTA");
        abierta.setFechaApertura(LocalDateTime.now().minusHours(4));
        abierta.setMontoInicial(new BigDecimal("100000.00"));

        Factura fEfectivo = new Factura();
        fEfectivo.setPagada(true);
        fEfectivo.setEstado(EstadoFacturaDTO.APROBADA);
        fEfectivo.setMetodoPago("Efectivo");
        fEfectivo.setTotal(50000.0);
        fEfectivo.setImpuestoMonto(new BigDecimal("3703.70"));
        fEfectivo.setPropina(new BigDecimal("4000.00"));

        Factura fDebito = new Factura();
        fDebito.setPagada(true);
        fDebito.setEstado(EstadoFacturaDTO.APROBADA);
        fDebito.setMetodoPago("Tarjeta débito");
        fDebito.setTotal(80000.0);

        Factura fCredito = new Factura();
        fCredito.setPagada(true);
        fCredito.setEstado(EstadoFacturaDTO.APROBADA);
        fCredito.setMetodoPago("Tarjeta crédito");
        fCredito.setTotal(40000.0);

        Factura fAnulada = new Factura();
        fAnulada.setPagada(false);
        fAnulada.setEstado(EstadoFacturaDTO.ANULADA);
        fAnulada.setMetodoPago("Efectivo");
        fAnulada.setTotal(99999.0);

        when(cierreCajaRep.findFirstByRestaurantIdAndEstadoOrderByFechaAperturaDesc(1L, "ABIERTA"))
                .thenReturn(Optional.of(abierta));
        when(facturaRep.findByRestaurantIdAndFechaBetween(eq(1L), any(), any()))
                .thenReturn(List.of(fEfectivo, fDebito, fCredito, fAnulada));
        when(cierreCajaRep.save(any(CierreCaja.class))).thenAnswer(inv -> inv.getArgument(0));

        CierreCaja cerrada = cajaService.cerrarCaja(1L, new BigDecimal("148000.00"), "Faltan 2000", "admin@test.com");

        assertEquals("CERRADA", cerrada.getEstado());
        assertEquals(new BigDecimal("50000.00"), cerrada.getTotalEfectivo());
        assertEquals(new BigDecimal("80000.00"), cerrada.getTotalDebito());
        assertEquals(new BigDecimal("40000.00"), cerrada.getTotalCredito());
        assertEquals(new BigDecimal("170000.00"), cerrada.getTotalVentas());
        assertEquals(new BigDecimal("3703.70"), cerrada.getTotalImpuestos());
        assertEquals(new BigDecimal("4000.00"), cerrada.getTotalPropinas());
        assertEquals(3, cerrada.getCantidadFacturas());
        assertEquals(1, cerrada.getCantidadAnuladas());
        assertEquals(new BigDecimal("150000.00"), cerrada.getEfectivoEsperado());
        assertEquals(new BigDecimal("-2000.00"), cerrada.getDiferencia());
    }
}
