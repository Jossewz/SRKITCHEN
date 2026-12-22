package com.example.rskitchen5.Model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cierres_caja", indexes = @Index(name = "idx_cierres_caja_restaurant", columnList = "restaurant_id"))
public class CierreCaja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "restaurant_id", nullable = false)
    private Long restaurantId;

    @Column(name = "estado", length = 20, nullable = false)
    private String estado = "ABIERTA";

    @Column(name = "fecha_apertura", nullable = false)
    private LocalDateTime fechaApertura;

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    @Column(name = "usuario_apertura", length = 150)
    private String usuarioApertura;

    @Column(name = "usuario_cierre", length = 150)
    private String usuarioCierre;

    @Column(name = "monto_inicial", precision = 12, scale = 2, nullable = false)
    private BigDecimal montoInicial = BigDecimal.ZERO;

    @Column(name = "total_efectivo", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalEfectivo = BigDecimal.ZERO;

    @Column(name = "total_debito", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalDebito = BigDecimal.ZERO;

    @Column(name = "total_credito", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalCredito = BigDecimal.ZERO;

    @Column(name = "total_otros", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalOtros = BigDecimal.ZERO;

    @Column(name = "total_ventas", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalVentas = BigDecimal.ZERO;

    @Column(name = "total_impuestos", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalImpuestos = BigDecimal.ZERO;

    @Column(name = "total_propinas", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalPropinas = BigDecimal.ZERO;

    @Column(name = "total_descuentos", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalDescuentos = BigDecimal.ZERO;

    @Column(name = "cantidad_facturas", nullable = false)
    private int cantidadFacturas = 0;

    @Column(name = "cantidad_anuladas", nullable = false)
    private int cantidadAnuladas = 0;

    @Column(name = "efectivo_esperado", precision = 12, scale = 2, nullable = false)
    private BigDecimal efectivoEsperado = BigDecimal.ZERO;

    @Column(name = "efectivo_contado", precision = 12, scale = 2)
    private BigDecimal efectivoContado;

    @Column(name = "diferencia", precision = 12, scale = 2)
    private BigDecimal diferencia;

    @Column(name = "observaciones", length = 500)
    private String observaciones;

    public CierreCaja() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public void setRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(LocalDateTime fechaApertura) {
        this.fechaApertura = fechaApertura;
    }

    public LocalDateTime getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(LocalDateTime fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public String getUsuarioApertura() {
        return usuarioApertura;
    }

    public void setUsuarioApertura(String usuarioApertura) {
        this.usuarioApertura = usuarioApertura;
    }

    public String getUsuarioCierre() {
        return usuarioCierre;
    }

    public void setUsuarioCierre(String usuarioCierre) {
        this.usuarioCierre = usuarioCierre;
    }

    public BigDecimal getMontoInicial() {
        return montoInicial != null ? montoInicial : BigDecimal.ZERO;
    }

    public void setMontoInicial(BigDecimal montoInicial) {
        this.montoInicial = montoInicial != null ? montoInicial : BigDecimal.ZERO;
    }

    public BigDecimal getTotalEfectivo() {
        return totalEfectivo != null ? totalEfectivo : BigDecimal.ZERO;
    }

    public void setTotalEfectivo(BigDecimal totalEfectivo) {
        this.totalEfectivo = totalEfectivo != null ? totalEfectivo : BigDecimal.ZERO;
    }

    public BigDecimal getTotalDebito() {
        return totalDebito != null ? totalDebito : BigDecimal.ZERO;
    }

    public void setTotalDebito(BigDecimal totalDebito) {
        this.totalDebito = totalDebito != null ? totalDebito : BigDecimal.ZERO;
    }

    public BigDecimal getTotalCredito() {
        return totalCredito != null ? totalCredito : BigDecimal.ZERO;
    }

    public void setTotalCredito(BigDecimal totalCredito) {
        this.totalCredito = totalCredito != null ? totalCredito : BigDecimal.ZERO;
    }

    public BigDecimal getTotalOtros() {
        return totalOtros != null ? totalOtros : BigDecimal.ZERO;
    }

    public void setTotalOtros(BigDecimal totalOtros) {
        this.totalOtros = totalOtros != null ? totalOtros : BigDecimal.ZERO;
    }

    public BigDecimal getTotalVentas() {
        return totalVentas != null ? totalVentas : BigDecimal.ZERO;
    }

    public void setTotalVentas(BigDecimal totalVentas) {
        this.totalVentas = totalVentas != null ? totalVentas : BigDecimal.ZERO;
    }

    public BigDecimal getTotalImpuestos() {
        return totalImpuestos != null ? totalImpuestos : BigDecimal.ZERO;
    }

    public void setTotalImpuestos(BigDecimal totalImpuestos) {
        this.totalImpuestos = totalImpuestos != null ? totalImpuestos : BigDecimal.ZERO;
    }

    public BigDecimal getTotalPropinas() {
        return totalPropinas != null ? totalPropinas : BigDecimal.ZERO;
    }

    public void setTotalPropinas(BigDecimal totalPropinas) {
        this.totalPropinas = totalPropinas != null ? totalPropinas : BigDecimal.ZERO;
    }

    public BigDecimal getTotalDescuentos() {
        return totalDescuentos != null ? totalDescuentos : BigDecimal.ZERO;
    }

    public void setTotalDescuentos(BigDecimal totalDescuentos) {
        this.totalDescuentos = totalDescuentos != null ? totalDescuentos : BigDecimal.ZERO;
    }

    public int getCantidadFacturas() {
        return cantidadFacturas;
    }

    public void setCantidadFacturas(int cantidadFacturas) {
        this.cantidadFacturas = cantidadFacturas;
    }

    public int getCantidadAnuladas() {
        return cantidadAnuladas;
    }

    public void setCantidadAnuladas(int cantidadAnuladas) {
        this.cantidadAnuladas = cantidadAnuladas;
    }

    public BigDecimal getEfectivoEsperado() {
        return efectivoEsperado != null ? efectivoEsperado : BigDecimal.ZERO;
    }

    public void setEfectivoEsperado(BigDecimal efectivoEsperado) {
        this.efectivoEsperado = efectivoEsperado != null ? efectivoEsperado : BigDecimal.ZERO;
    }

    public BigDecimal getEfectivoContado() {
        return efectivoContado;
    }

    public void setEfectivoContado(BigDecimal efectivoContado) {
        this.efectivoContado = efectivoContado;
    }

    public BigDecimal getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(BigDecimal diferencia) {
        this.diferencia = diferencia;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
