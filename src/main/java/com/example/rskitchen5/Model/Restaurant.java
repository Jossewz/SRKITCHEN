package com.example.rskitchen5.Model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

import java.math.BigDecimal;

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
}
