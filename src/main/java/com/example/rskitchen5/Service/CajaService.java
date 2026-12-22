package com.example.rskitchen5.Service;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.CierreCaja;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Repository.CierreCajaRep;
import com.example.rskitchen5.Repository.FacturaRep;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CajaService {

    public record ResumenCaja(
            BigDecimal totalEfectivo,
            BigDecimal totalDebito,
            BigDecimal totalCredito,
            BigDecimal totalOtros,
            BigDecimal totalVentas,
            BigDecimal totalImpuestos,
            BigDecimal totalPropinas,
            BigDecimal totalDescuentos,
            int cantidadFacturas,
            int cantidadAnuladas
    ) {}

    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Autowired
    private CierreCajaRep cierreCajaRep;

    @Autowired
    private FacturaRep facturaRep;

    public Optional<CierreCaja> obtenerCajaAbierta(Long restaurantId) {
        if (restaurantId == null) {
            return Optional.empty();
        }
        return cierreCajaRep.findFirstByRestaurantIdAndEstadoOrderByFechaAperturaDesc(restaurantId, "ABIERTA");
    }

    public List<CierreCaja> listarHistorial(Long restaurantId) {
        if (restaurantId == null) {
            return List.of();
        }
        return cierreCajaRep.findByRestaurantIdOrderByFechaAperturaDesc(restaurantId);
    }

    public CierreCaja abrirCaja(Long restaurantId, BigDecimal montoInicial, String usuario) {
        if (restaurantId == null) {
            throw new IllegalStateException("No se pudo identificar el restaurante activo.");
        }
        if (obtenerCajaAbierta(restaurantId).isPresent()) {
            throw new IllegalStateException("Ya existe un turno de caja abierto. Ciérralo antes de abrir uno nuevo.");
        }
        CierreCaja caja = new CierreCaja();
        caja.setRestaurantId(restaurantId);
        caja.setEstado("ABIERTA");
        caja.setFechaApertura(LocalDateTime.now());
        caja.setUsuarioApertura(usuario);
        BigDecimal base = normalizar(montoInicial);
        caja.setMontoInicial(base);
        caja.setEfectivoEsperado(base);
        return cierreCajaRep.save(caja);
    }

    public ResumenCaja calcularResumen(Long restaurantId, LocalDateTime desde, LocalDateTime hasta) {
        List<Factura> facturas = facturaRep.findByRestaurantIdAndFechaBetween(restaurantId, desde, hasta);

        BigDecimal efectivo = BigDecimal.ZERO;
        BigDecimal debito = BigDecimal.ZERO;
        BigDecimal credito = BigDecimal.ZERO;
        BigDecimal otros = BigDecimal.ZERO;
        BigDecimal ventas = BigDecimal.ZERO;
        BigDecimal impuestos = BigDecimal.ZERO;
        BigDecimal propinas = BigDecimal.ZERO;
        BigDecimal descuentos = BigDecimal.ZERO;
        int cantPagadas = 0;
        int cantAnuladas = 0;

        for (Factura f : facturas) {
            if (f.getEstado() == EstadoFacturaDTO.ANULADA) {
                cantAnuladas++;
                continue;
            }
            if (!f.isPagada()) {
                continue;
            }
            cantPagadas++;
            BigDecimal total = BigDecimal.valueOf(f.getTotal()).setScale(2, RoundingMode.HALF_UP);
            ventas = ventas.add(total);
            impuestos = impuestos.add(normalizar(f.getImpuestoMonto()));
            propinas = propinas.add(normalizar(f.getPropina()));
            descuentos = descuentos.add(normalizar(f.getDescuento()));

            String metodo = f.getMetodoPago() != null ? f.getMetodoPago().toLowerCase() : "";
            if (metodo.contains("efectivo")) {
                efectivo = efectivo.add(total);
            } else if (metodo.contains("débito") || metodo.contains("debito")) {
                debito = debito.add(total);
            } else if (metodo.contains("crédito") || metodo.contains("credito")) {
                credito = credito.add(total);
            } else {
                otros = otros.add(total);
            }
        }

        return new ResumenCaja(
                efectivo.setScale(2, RoundingMode.HALF_UP),
                debito.setScale(2, RoundingMode.HALF_UP),
                credito.setScale(2, RoundingMode.HALF_UP),
                otros.setScale(2, RoundingMode.HALF_UP),
                ventas.setScale(2, RoundingMode.HALF_UP),
                impuestos.setScale(2, RoundingMode.HALF_UP),
                propinas.setScale(2, RoundingMode.HALF_UP),
                descuentos.setScale(2, RoundingMode.HALF_UP),
                cantPagadas,
                cantAnuladas
        );
    }

    public CierreCaja cerrarCaja(Long restaurantId, BigDecimal efectivoContado, String observaciones, String usuario) {
        CierreCaja caja = obtenerCajaAbierta(restaurantId)
                .orElseThrow(() -> new IllegalStateException("No hay un turno de caja abierto para cerrar."));

        LocalDateTime ahora = LocalDateTime.now();
        ResumenCaja resumen = calcularResumen(restaurantId, caja.getFechaApertura(), ahora);

        BigDecimal esperado = caja.getMontoInicial().add(resumen.totalEfectivo()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal contado = normalizar(efectivoContado);
        BigDecimal diferencia = contado.subtract(esperado).setScale(2, RoundingMode.HALF_UP);

        caja.setTotalEfectivo(resumen.totalEfectivo());
        caja.setTotalDebito(resumen.totalDebito());
        caja.setTotalCredito(resumen.totalCredito());
        caja.setTotalOtros(resumen.totalOtros());
        caja.setTotalVentas(resumen.totalVentas());
        caja.setTotalImpuestos(resumen.totalImpuestos());
        caja.setTotalPropinas(resumen.totalPropinas());
        caja.setTotalDescuentos(resumen.totalDescuentos());
        caja.setCantidadFacturas(resumen.cantidadFacturas());
        caja.setCantidadAnuladas(resumen.cantidadAnuladas());
        caja.setEfectivoEsperado(esperado);
        caja.setEfectivoContado(contado);
        caja.setDiferencia(diferencia);
        caja.setObservaciones((observaciones != null && !observaciones.isBlank()) ? observaciones.trim() : null);
        caja.setFechaCierre(ahora);
        caja.setUsuarioCierre(usuario);
        caja.setEstado("CERRADA");

        return cierreCajaRep.save(caja);
    }

    private BigDecimal normalizar(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            return CERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
