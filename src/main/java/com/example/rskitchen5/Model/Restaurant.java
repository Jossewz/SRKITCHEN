package com.example.rskitchen5.Model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "restaurants")
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String correo;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false)
    private String contraseña;

    @Column(nullable = false)
    private boolean activo = true;

    // ── Perfil fiscal y de marca (multi-país: CO / ES / personalizado) ──
    @Column(name = "pais", length = 10, nullable = false)
    private String pais = "CO";

    @Column(name = "razon_social", length = 255)
    private String razonSocial;

    @Column(name = "etiqueta_id_fiscal", length = 30, nullable = false)
    private String etiquetaIdFiscal = "NIT";

    @Column(name = "identificacion_fiscal", length = 60)
    private String identificacionFiscal;

    @Column(name = "direccion", length = 255)
    private String direccion;

    @Column(name = "ciudad", length = 120)
    private String ciudad;

    @Column(name = "telefono", length = 50)
    private String telefono;

    @Column(name = "regimen_fiscal", length = 120)
    private String regimenFiscal = "Impuesto Nacional al Consumo (INC)";

    @Column(name = "moneda", length = 10, nullable = false)
    private String moneda = "COP";

    @Column(name = "simbolo_moneda", length = 10, nullable = false)
    private String simboloMoneda = "$";

    @Column(name = "impuesto_tipo", length = 30, nullable = false)
    private String impuestoTipo = "INC";

    @Column(name = "impuesto_porcentaje", precision = 5, scale = 2, nullable = false)
    private BigDecimal impuestoPorcentaje = new BigDecimal("8.00");

    @Column(name = "precio_incluye_impuesto", nullable = false)
    private boolean precioIncluyeImpuesto = true;

    @Column(name = "propina_sugerida_porcentaje", precision = 5, scale = 2, nullable = false)
    private BigDecimal propinaSugeridaPorcentaje = new BigDecimal("10.00");

    @Column(name = "prefijo_factura", length = 20, nullable = false)
    private String prefijoFactura = "POS-";

    @Column(name = "consecutivo_factura", nullable = false)
    private Long consecutivoFactura = 1L;

    @Column(name = "titulo_documento", length = 120, nullable = false)
    private String tituloDocumento = "Comprobante de Consumo / POS";

    @Column(name = "resolucion_fiscal", length = 300)
    private String resolucionFiscal;

    @Column(name = "pie_legal", length = 500)
    private String pieLegal = "Gracias por su visita. La propina es voluntaria (Ley 1935 de 2018).";

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    // ── Plan SaaS, suscripción y cuotas de uso ──
    @Column(name = "plan_codigo", length = 30, nullable = false)
    private String planCodigo = "TRIAL";

    @Column(name = "estado_suscripcion", length = 30, nullable = false)
    private String estadoSuscripcion = "TRIAL";

    @Column(name = "suscripcion_vence_en")
    private LocalDate suscripcionVenceEn;

    @Column(name = "max_mesas", nullable = false)
    private Integer maxMesas = 15;

    @Column(name = "max_meseros", nullable = false)
    private Integer maxMeseros = 5;

    @Column(name = "max_consultas_ia_mes", nullable = false)
    private Integer maxConsultasIaMes = 100;

    @Column(name = "consultas_ia_mes_actual", nullable = false)
    private Integer consultasIaMesActual = 0;

    @Column(name = "periodo_ia_actual", length = 7)
    private String periodoIaActual;

    // ── Configuración de facturación electrónica (DIAN / VeriFactu) ──
    @Column(name = "fe_habilitada", nullable = false)
    private boolean feHabilitada = false;

    @Column(name = "fe_proveedor", length = 40, nullable = false)
    private String feProveedor = "SIMULADO";

    @Column(name = "fe_ambiente", length = 20, nullable = false)
    private String feAmbiente = "PRUEBAS";

    @Column(name = "fe_endpoint_url", length = 500)
    private String feEndpointUrl;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(name = "fe_api_key", length = 255)
    private String feApiKey;

    public Restaurant() {
    }

    public Restaurant(Long id, String nombre, String correo, String contraseña) {
        this.id = id;
        this.nombre = nombre;
        this.correo = correo;
        this.contraseña = contraseña;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContraseña() {
        return contraseña;
    }

    public void setContraseña(String contraseña) {
        this.contraseña = contraseña;
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public void setPassword(String password) {
        if (this.contraseña == null || this.contraseña.isEmpty()) {
            this.contraseña = password;
        }
    }

    public String getPassword() {
        return this.contraseña;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public String getPais() {
        return pais != null ? pais : "CO";
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getEtiquetaIdFiscal() {
        return etiquetaIdFiscal != null ? etiquetaIdFiscal : "NIT";
    }

    public void setEtiquetaIdFiscal(String etiquetaIdFiscal) {
        this.etiquetaIdFiscal = etiquetaIdFiscal;
    }

    public String getIdentificacionFiscal() {
        return identificacionFiscal;
    }

    public void setIdentificacionFiscal(String identificacionFiscal) {
        this.identificacionFiscal = identificacionFiscal;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getRegimenFiscal() {
        return regimenFiscal;
    }

    public void setRegimenFiscal(String regimenFiscal) {
        this.regimenFiscal = regimenFiscal;
    }

    public String getMoneda() {
        return moneda != null ? moneda : "COP";
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public String getSimboloMoneda() {
        return simboloMoneda != null ? simboloMoneda : "$";
    }

    public void setSimboloMoneda(String simboloMoneda) {
        this.simboloMoneda = simboloMoneda;
    }

    public String getImpuestoTipo() {
        return impuestoTipo != null ? impuestoTipo : "INC";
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

    public boolean isPrecioIncluyeImpuesto() {
        return precioIncluyeImpuesto;
    }

    public void setPrecioIncluyeImpuesto(boolean precioIncluyeImpuesto) {
        this.precioIncluyeImpuesto = precioIncluyeImpuesto;
    }

    public BigDecimal getPropinaSugeridaPorcentaje() {
        return propinaSugeridaPorcentaje != null ? propinaSugeridaPorcentaje : BigDecimal.ZERO;
    }

    public void setPropinaSugeridaPorcentaje(BigDecimal propinaSugeridaPorcentaje) {
        this.propinaSugeridaPorcentaje = propinaSugeridaPorcentaje != null ? propinaSugeridaPorcentaje : BigDecimal.ZERO;
    }

    public String getPrefijoFactura() {
        return prefijoFactura != null ? prefijoFactura : "POS-";
    }

    public void setPrefijoFactura(String prefijoFactura) {
        this.prefijoFactura = prefijoFactura;
    }

    public Long getConsecutivoFactura() {
        return consecutivoFactura != null && consecutivoFactura >= 1 ? consecutivoFactura : 1L;
    }

    public void setConsecutivoFactura(Long consecutivoFactura) {
        this.consecutivoFactura = consecutivoFactura != null && consecutivoFactura >= 1 ? consecutivoFactura : 1L;
    }

    public String getTituloDocumento() {
        return tituloDocumento != null ? tituloDocumento : "Comprobante de Consumo / POS";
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

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public String getPlanCodigo() {
        return planCodigo != null ? planCodigo : "TRIAL";
    }

    public void setPlanCodigo(String planCodigo) {
        this.planCodigo = planCodigo;
    }

    public String getEstadoSuscripcion() {
        return estadoSuscripcion != null ? estadoSuscripcion : "TRIAL";
    }

    public void setEstadoSuscripcion(String estadoSuscripcion) {
        this.estadoSuscripcion = estadoSuscripcion;
    }

    public LocalDate getSuscripcionVenceEn() {
        return suscripcionVenceEn;
    }

    public void setSuscripcionVenceEn(LocalDate suscripcionVenceEn) {
        this.suscripcionVenceEn = suscripcionVenceEn;
    }

    public Integer getMaxMesas() {
        return maxMesas != null ? maxMesas : 15;
    }

    public void setMaxMesas(Integer maxMesas) {
        this.maxMesas = maxMesas != null ? maxMesas : 15;
    }

    public Integer getMaxMeseros() {
        return maxMeseros != null ? maxMeseros : 5;
    }

    public void setMaxMeseros(Integer maxMeseros) {
        this.maxMeseros = maxMeseros != null ? maxMeseros : 5;
    }

    public Integer getMaxConsultasIaMes() {
        return maxConsultasIaMes != null ? maxConsultasIaMes : 100;
    }

    public void setMaxConsultasIaMes(Integer maxConsultasIaMes) {
        this.maxConsultasIaMes = maxConsultasIaMes != null ? maxConsultasIaMes : 100;
    }

    public Integer getConsultasIaMesActual() {
        return consultasIaMesActual != null ? consultasIaMesActual : 0;
    }

    public void setConsultasIaMesActual(Integer consultasIaMesActual) {
        this.consultasIaMesActual = consultasIaMesActual != null ? consultasIaMesActual : 0;
    }

    public String getPeriodoIaActual() {
        return periodoIaActual;
    }

    public void setPeriodoIaActual(String periodoIaActual) {
        this.periodoIaActual = periodoIaActual;
    }

    public boolean isFeHabilitada() {
        return feHabilitada;
    }

    public void setFeHabilitada(boolean feHabilitada) {
        this.feHabilitada = feHabilitada;
    }

    public String getFeProveedor() {
        return feProveedor != null ? feProveedor : "SIMULADO";
    }

    public void setFeProveedor(String feProveedor) {
        this.feProveedor = feProveedor != null ? feProveedor : "SIMULADO";
    }

    public String getFeAmbiente() {
        return feAmbiente != null ? feAmbiente : "PRUEBAS";
    }

    public void setFeAmbiente(String feAmbiente) {
        this.feAmbiente = feAmbiente != null ? feAmbiente : "PRUEBAS";
    }

    public String getFeEndpointUrl() {
        return feEndpointUrl;
    }

    public void setFeEndpointUrl(String feEndpointUrl) {
        this.feEndpointUrl = feEndpointUrl;
    }

    public String getFeApiKey() {
        return feApiKey;
    }

    public void setFeApiKey(String feApiKey) {
        this.feApiKey = feApiKey;
    }
}
