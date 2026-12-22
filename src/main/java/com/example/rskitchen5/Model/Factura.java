package com.example.rskitchen5.Model;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "facturas",
    uniqueConstraints = @UniqueConstraint(name = "uk_facturas_restaurant_numero", columnNames = {"restaurant_id", "numero_factura"}),
    indexes = @Index(name = "idx_facturas_restaurant", columnList = "restaurant_id")
)
public class Factura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String pedidoId;
    private String mesaNum;
    private String meseroName;
    private LocalDateTime fecha;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "factura_items",
        joinColumns = @JoinColumn(name = "factura_id"),
        inverseJoinColumns = @JoinColumn(name = "item_id")
    )
    private List<ItemPedido> items = new ArrayList<>();

    private double total;
    private boolean pagada;

    @Enumerated(EnumType.STRING)
    private EstadoFacturaDTO estado;

    @Column(name = "restaurant_id")
    private Long restaurantId;

    // ── Consecutivo y desglose monetario exacto (BigDecimal) ──
    @Column(name = "numero_factura", length = 50)
    private String numeroFactura;

    @Column(name = "subtotal", precision = 12, scale = 2, nullable = false)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "descuento", precision = 12, scale = 2, nullable = false)
    private BigDecimal descuento = BigDecimal.ZERO;

    @Column(name = "impuesto_tipo", length = 30)
    private String impuestoTipo;

    @Column(name = "impuesto_porcentaje", precision = 5, scale = 2, nullable = false)
    private BigDecimal impuestoPorcentaje = BigDecimal.ZERO;

    @Column(name = "impuesto_incluido", nullable = false)
    private boolean impuestoIncluido = true;

    @Column(name = "impuesto_monto", precision = 12, scale = 2, nullable = false)
    private BigDecimal impuestoMonto = BigDecimal.ZERO;

    @Column(name = "propina", precision = 12, scale = 2, nullable = false)
    private BigDecimal propina = BigDecimal.ZERO;

    @Column(name = "monto_recibido", precision = 12, scale = 2)
    private BigDecimal montoRecibido;

    @Column(name = "cambio", precision = 12, scale = 2)
    private BigDecimal cambio;

    @Column(name = "metodo_pago", length = 60)
    private String metodoPago;

    // ── Snapshot fiscal inmutable del restaurante al momento de emitir ──
    @Column(name = "restaurante_nombre", length = 255)
    private String restauranteNombre;

    @Column(name = "restaurante_razon_social", length = 255)
    private String restauranteRazonSocial;

    @Column(name = "restaurante_etiqueta_id_fiscal", length = 30)
    private String restauranteEtiquetaIdFiscal;

    @Column(name = "restaurante_id_fiscal", length = 60)
    private String restauranteIdFiscal;

    @Column(name = "restaurante_direccion", length = 255)
    private String restauranteDireccion;

    @Column(name = "restaurante_ciudad", length = 120)
    private String restauranteCiudad;

    @Column(name = "restaurante_telefono", length = 50)
    private String restauranteTelefono;

    @Column(name = "restaurante_regimen", length = 120)
    private String restauranteRegimen;

    @Column(name = "restaurante_moneda", length = 10)
    private String restauranteMoneda;

    @Column(name = "restaurante_simbolo_moneda", length = 10)
    private String restauranteSimboloMoneda;

    @Column(name = "titulo_documento", length = 120)
    private String tituloDocumento;

    @Column(name = "resolucion_fiscal", length = 300)
    private String resolucionFiscal;

    @Column(name = "pie_legal", length = 500)
    private String pieLegal;

    @Column(name = "restaurante_logo_url", length = 500)
    private String restauranteLogoUrl;

    // ── Datos opcionales del cliente ──
    @Column(name = "cliente_nombre", length = 150)
    private String clienteNombre;

    @Column(name = "cliente_documento", length = 60)
    private String clienteDocumento;

    @Column(name = "cliente_correo", length = 150)
    private String clienteCorreo;

    // ── Auditoría de anulación ──
    @Column(name = "motivo_anulacion", length = 300)
    private String motivoAnulacion;

    @Column(name = "anulado_por", length = 150)
    private String anuladoPor;

    @Column(name = "fecha_anulacion")
    private LocalDateTime fechaAnulacion;

    // ── Facturación electrónica (DIAN CUFE / VeriFactu Huella) ──
    @Column(name = "fe_estado", length = 30)
    private String feEstado;

    @Column(name = "fe_codigo_unico", length = 160)
    private String feCodigoUnico;

    @Column(name = "fe_qr_contenido", length = 500)
    private String feQrContenido;

    @Column(name = "fe_enviada_en")
    private LocalDateTime feEnviadaEn;

    @Column(name = "fe_respuesta_proveedor", length = 500)
    private String feRespuestaProveedor;

    public Factura() {
        this.estado = EstadoFacturaDTO.PENDIENTE;
        this.fecha = LocalDateTime.now();
    }

    public Factura(EstadoFacturaDTO estado, LocalDateTime fecha, Long id, List<ItemPedido> items, String mesaNum, String meseroName, boolean pagada, String pedidoId, double total) {
        this.estado = estado != null ? estado : EstadoFacturaDTO.PENDIENTE;
        this.fecha = fecha != null ? fecha : LocalDateTime.now();
        this.id = id;
        this.items = items != null ? items : new ArrayList<>();
        this.mesaNum = mesaNum;
        this.meseroName = meseroName;
        this.pagada = pagada;
        this.pedidoId = pedidoId;
        this.total = total;
    }

    public EstadoFacturaDTO getEstado() {
        return estado;
    }

    public void setEstado(EstadoFacturaDTO estado) {
        this.estado = estado;
    }

    public String getId() {
        return id != null ? String.valueOf(id) : null;
    }

    public void setId(String id) {
        if (id != null && !id.trim().isEmpty()) {
            try {
                this.id = Long.parseLong(id);
            } catch (NumberFormatException ignored) {}
        }
    }

    public Long getIdLong() {
        return id;
    }

    public void setIdLong(Long id) {
        this.id = id;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public List<ItemPedido> getItems() {
        return items != null ? items : new ArrayList<>();
    }

    public void setItems(List<ItemPedido> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    public String getMesaNum() {
        return mesaNum;
    }

    public void setMesaNum(String mesaNum) {
        this.mesaNum = mesaNum;
    }

    public String getMeseroName() {
        return meseroName;
    }

    public void setMeseroName(String meseroName) {
        this.meseroName = meseroName;
    }

    public boolean isPagada() {
        return pagada;
    }

    public void setPagada(boolean pagada) {
        this.pagada = pagada;
    }

    public String getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(String pedidoId) {
        this.pedidoId = pedidoId;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public void setRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public String getNumeroFactura() {
        return numeroFactura;
    }

    public void setNumeroFactura(String numeroFactura) {
        this.numeroFactura = numeroFactura;
    }

    public BigDecimal getSubtotal() {
        return subtotal != null ? subtotal : BigDecimal.ZERO;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal != null ? subtotal : BigDecimal.ZERO;
    }

    public BigDecimal getDescuento() {
        return descuento != null ? descuento : BigDecimal.ZERO;
    }

    public void setDescuento(BigDecimal descuento) {
        this.descuento = descuento != null ? descuento : BigDecimal.ZERO;
    }

    public String getImpuestoTipo() {
        return impuestoTipo;
    }

    public void setImpuestoTipo(String impuestoTipo) {
        this.impuestoTipo = impuestoTipo;
    }

    public BigDecimal getImpuestoPorcentaje() {
        return impuestoPorcentaje != null ? impuestoPorcentaje : BigDecimal.ZERO;
    }

    public void setImpuestoPorcentaje(BigDecimal impuestoPorcentaje) {
        this.impuestoPorcentaje = impuestoPorcentaje != null ? impuestoPorcentaje : BigDecimal.ZERO;
    }

    public boolean isImpuestoIncluido() {
        return impuestoIncluido;
    }

    public void setImpuestoIncluido(boolean impuestoIncluido) {
        this.impuestoIncluido = impuestoIncluido;
    }

    public BigDecimal getImpuestoMonto() {
        return impuestoMonto != null ? impuestoMonto : BigDecimal.ZERO;
    }

    public void setImpuestoMonto(BigDecimal impuestoMonto) {
        this.impuestoMonto = impuestoMonto != null ? impuestoMonto : BigDecimal.ZERO;
    }

    public BigDecimal getPropina() {
        return propina != null ? propina : BigDecimal.ZERO;
    }

    public void setPropina(BigDecimal propina) {
        this.propina = propina != null ? propina : BigDecimal.ZERO;
    }

    public BigDecimal getMontoRecibido() {
        return montoRecibido;
    }

    public void setMontoRecibido(BigDecimal montoRecibido) {
        this.montoRecibido = montoRecibido;
    }

    public BigDecimal getCambio() {
        return cambio;
    }

    public void setCambio(BigDecimal cambio) {
        this.cambio = cambio;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public String getRestauranteNombre() {
        return restauranteNombre;
    }

    public void setRestauranteNombre(String restauranteNombre) {
        this.restauranteNombre = restauranteNombre;
    }

    public String getRestauranteRazonSocial() {
        return restauranteRazonSocial;
    }

    public void setRestauranteRazonSocial(String restauranteRazonSocial) {
        this.restauranteRazonSocial = restauranteRazonSocial;
    }

    public String getRestauranteEtiquetaIdFiscal() {
        return restauranteEtiquetaIdFiscal;
    }

    public void setRestauranteEtiquetaIdFiscal(String restauranteEtiquetaIdFiscal) {
        this.restauranteEtiquetaIdFiscal = restauranteEtiquetaIdFiscal;
    }

    public String getRestauranteIdFiscal() {
        return restauranteIdFiscal;
    }

    public void setRestauranteIdFiscal(String restauranteIdFiscal) {
        this.restauranteIdFiscal = restauranteIdFiscal;
    }

    public String getRestauranteDireccion() {
        return restauranteDireccion;
    }

    public void setRestauranteDireccion(String restauranteDireccion) {
        this.restauranteDireccion = restauranteDireccion;
    }

    public String getRestauranteCiudad() {
        return restauranteCiudad;
    }

    public void setRestauranteCiudad(String restauranteCiudad) {
        this.restauranteCiudad = restauranteCiudad;
    }

    public String getRestauranteTelefono() {
        return restauranteTelefono;
    }

    public void setRestauranteTelefono(String restauranteTelefono) {
        this.restauranteTelefono = restauranteTelefono;
    }

    public String getRestauranteRegimen() {
        return restauranteRegimen;
    }

    public void setRestauranteRegimen(String restauranteRegimen) {
        this.restauranteRegimen = restauranteRegimen;
    }

    public String getRestauranteMoneda() {
        return restauranteMoneda;
    }

    public void setRestauranteMoneda(String restauranteMoneda) {
        this.restauranteMoneda = restauranteMoneda;
    }

    public String getRestauranteSimboloMoneda() {
        return restauranteSimboloMoneda != null ? restauranteSimboloMoneda : "$";
    }

    public void setRestauranteSimboloMoneda(String restauranteSimboloMoneda) {
        this.restauranteSimboloMoneda = restauranteSimboloMoneda;
    }

    public String getTituloDocumento() {
        return tituloDocumento;
    }

    public void setTituloDocumento(String tituloDocumento) {
        this.tituloDocumento = tituloDocumento;
    }

    public String getResolucionFiscal() {
        return resolucionFiscal;
    }

    public void setResolucionFiscal(String resolucionFiscal) {
        this.resolucionFiscal = resolucionFiscal;
    }

    public String getPieLegal() {
        return pieLegal;
    }

    public void setPieLegal(String pieLegal) {
        this.pieLegal = pieLegal;
    }

    public String getRestauranteLogoUrl() {
        return restauranteLogoUrl;
    }

    public void setRestauranteLogoUrl(String restauranteLogoUrl) {
        this.restauranteLogoUrl = restauranteLogoUrl;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteDocumento() {
        return clienteDocumento;
    }

    public void setClienteDocumento(String clienteDocumento) {
        this.clienteDocumento = clienteDocumento;
    }

    public String getClienteCorreo() {
        return clienteCorreo;
    }

    public void setClienteCorreo(String clienteCorreo) {
        this.clienteCorreo = clienteCorreo;
    }

    public String getFolioVisible() {
        return (numeroFactura != null && !numeroFactura.isBlank())
                ? numeroFactura
                : ("#" + (id != null ? id : "0"));
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setMotivoAnulacion(String motivoAnulacion) {
        this.motivoAnulacion = motivoAnulacion;
    }

    public String getAnuladoPor() {
        return anuladoPor;
    }

    public void setAnuladoPor(String anuladoPor) {
        this.anuladoPor = anuladoPor;
    }

    public LocalDateTime getFechaAnulacion() {
        return fechaAnulacion;
    }

    public void setFechaAnulacion(LocalDateTime fechaAnulacion) {
        this.fechaAnulacion = fechaAnulacion;
    }

    public String getFeEstado() {
        return feEstado;
    }

    public void setFeEstado(String feEstado) {
        this.feEstado = feEstado;
    }

    public String getFeCodigoUnico() {
        return feCodigoUnico;
    }

    public void setFeCodigoUnico(String feCodigoUnico) {
        this.feCodigoUnico = feCodigoUnico;
    }

    public String getFeQrContenido() {
        return feQrContenido;
    }

    public void setFeQrContenido(String feQrContenido) {
        this.feQrContenido = feQrContenido;
    }

    public LocalDateTime getFeEnviadaEn() {
        return feEnviadaEn;
    }

    public void setFeEnviadaEn(LocalDateTime feEnviadaEn) {
        this.feEnviadaEn = feEnviadaEn;
    }

    public String getFeRespuestaProveedor() {
        return feRespuestaProveedor;
    }

    public void setFeRespuestaProveedor(String feRespuestaProveedor) {
        this.feRespuestaProveedor = feRespuestaProveedor;
    }
}
