package com.example.rskitchen5.Service;

import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.ItemPedido;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.RestaurantRep;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Transactional
public class FacturacionFiscalService {

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Autowired
    private RestaurantRep restaurantRep;

    public BigDecimal calcularBrutoItems(List<ItemPedido> items) {
        if (items == null || items.isEmpty()) {
            return CERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ItemPedido item : items) {
            if (item == null || item.getPrice() == null) {
                continue;
            }
            int unidades = (item.getUnidades() != null && item.getUnidades() > 0) ? item.getUnidades() : 1;
            BigDecimal precio = BigDecimal.valueOf(item.getPrice());
            total = total.add(precio.multiply(BigDecimal.valueOf(unidades)));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public void aplicarCalculoFiscal(Factura factura, BigDecimal brutoItems, BigDecimal descuento, BigDecimal propina) {
        BigDecimal bruto = normalizar(brutoItems);
        BigDecimal desc = normalizar(descuento);
        if (desc.compareTo(bruto) > 0) {
            desc = bruto;
        }
        BigDecimal netoConsumo = bruto.subtract(desc).setScale(2, RoundingMode.HALF_UP);

        String tipo = factura.getImpuestoTipo() != null ? factura.getImpuestoTipo().trim().toUpperCase() : "EXENTO";
        BigDecimal pct = normalizar(factura.getImpuestoPorcentaje());
        boolean incluido = factura.isImpuestoIncluido();

        BigDecimal subtotal;
        BigDecimal impuestoMonto;
        BigDecimal totalSinPropina;

        if ("EXENTO".equals(tipo) || pct.compareTo(BigDecimal.ZERO) <= 0) {
            subtotal = netoConsumo;
            impuestoMonto = CERO;
            totalSinPropina = netoConsumo;
        } else if (incluido) {
            BigDecimal divisor = BigDecimal.ONE.add(pct.divide(CIEN, 6, RoundingMode.HALF_UP));
            subtotal = netoConsumo.divide(divisor, 2, RoundingMode.HALF_UP);
            impuestoMonto = netoConsumo.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
            totalSinPropina = netoConsumo;
        } else {
            subtotal = netoConsumo;
            impuestoMonto = subtotal.multiply(pct).divide(CIEN, 2, RoundingMode.HALF_UP);
            totalSinPropina = subtotal.add(impuestoMonto).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal propinaSegura = normalizar(propina);
        BigDecimal totalFinal = totalSinPropina.add(propinaSegura).setScale(2, RoundingMode.HALF_UP);

        factura.setSubtotal(subtotal);
        factura.setDescuento(desc);
        factura.setImpuestoMonto(impuestoMonto);
        factura.setPropina(propinaSegura);
        factura.setTotal(totalFinal.doubleValue());
    }

    public void emitirFacturaParaRestaurante(Factura factura, Restaurant restaurant, List<ItemPedido> items) {
        if (restaurant != null) {
            long consecutivo = restaurant.getConsecutivoFactura();
            String prefijo = restaurant.getPrefijoFactura();
            String numero = prefijo + String.format("%04d", consecutivo);

            restaurant.setConsecutivoFactura(consecutivo + 1L);
            restaurantRep.save(restaurant);

            factura.setRestaurantId(restaurant.getId());
            factura.setNumeroFactura(numero);
            factura.setRestauranteNombre(restaurant.getNombre());
            factura.setRestauranteRazonSocial(restaurant.getRazonSocial());
            factura.setRestauranteEtiquetaIdFiscal(restaurant.getEtiquetaIdFiscal());
            factura.setRestauranteIdFiscal(restaurant.getIdentificacionFiscal());
            factura.setRestauranteDireccion(restaurant.getDireccion());
            factura.setRestauranteCiudad(restaurant.getCiudad());
            factura.setRestauranteTelefono(restaurant.getTelefono());
            factura.setRestauranteRegimen(restaurant.getRegimenFiscal());
            factura.setRestauranteMoneda(restaurant.getMoneda());
            factura.setRestauranteSimboloMoneda(restaurant.getSimboloMoneda());
            factura.setTituloDocumento(restaurant.getTituloDocumento());
            factura.setResolucionFiscal(restaurant.getResolucionFiscal());
            factura.setPieLegal(restaurant.getPieLegal());
            factura.setRestauranteLogoUrl(restaurant.getLogoUrl());

            factura.setImpuestoTipo(restaurant.getImpuestoTipo());
            factura.setImpuestoPorcentaje(restaurant.getImpuestoPorcentaje());
            factura.setImpuestoIncluido(restaurant.isPrecioIncluyeImpuesto());
        } else {
            factura.setImpuestoTipo("EXENTO");
            factura.setImpuestoPorcentaje(CERO);
            factura.setImpuestoIncluido(true);
        }

        if (factura.getClienteNombre() == null || factura.getClienteNombre().isBlank()) {
            factura.setClienteNombre("Consumidor Final");
        }
        if (factura.getClienteDocumento() == null || factura.getClienteDocumento().isBlank()) {
            factura.setClienteDocumento("222222222222");
        }

        BigDecimal bruto = calcularBrutoItems(items);
        aplicarCalculoFiscal(factura, bruto, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public BigDecimal liquidarPagoFactura(
            Factura factura,
            BigDecimal descuento,
            BigDecimal propina,
            BigDecimal montoRecibido,
            String metodoPago,
            String clienteNombre,
            String clienteDocumento,
            String clienteCorreo) {

        BigDecimal bruto = calcularBrutoItems(factura.getItems());
        if (bruto.compareTo(BigDecimal.ZERO) == 0 && factura.getTotal() > 0) {
            bruto = BigDecimal.valueOf(factura.getTotal()).setScale(2, RoundingMode.HALF_UP);
        }

        aplicarCalculoFiscal(factura, bruto, descuento, propina);

        BigDecimal totalFinal = BigDecimal.valueOf(factura.getTotal()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal recibido = (montoRecibido != null && montoRecibido.compareTo(BigDecimal.ZERO) > 0)
                ? montoRecibido.setScale(2, RoundingMode.HALF_UP)
                : totalFinal;
        BigDecimal cambio = recibido.subtract(totalFinal);
        if (cambio.compareTo(BigDecimal.ZERO) < 0) {
            cambio = CERO;
        }

        factura.setMetodoPago(metodoPago);
        factura.setMontoRecibido(recibido);
        factura.setCambio(cambio);

        factura.setClienteNombre((clienteNombre != null && !clienteNombre.isBlank()) ? clienteNombre.trim() : "Consumidor Final");
        factura.setClienteDocumento((clienteDocumento != null && !clienteDocumento.isBlank()) ? clienteDocumento.trim() : "222222222222");
        factura.setClienteCorreo((clienteCorreo != null && !clienteCorreo.isBlank()) ? clienteCorreo.trim() : null);

        return totalFinal;
    }

    private BigDecimal normalizar(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            return CERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
