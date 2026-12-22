package com.example.rskitchen5.Service;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Repository.FacturaRep;
import com.example.rskitchen5.Repository.RestaurantRep;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FacturacionElectronicaService {

    @Autowired
    private FacturaRep facturaRep;

    @Autowired
    private RestaurantRep restaurantRep;

    @Autowired
    private List<FacturacionElectronicaProvider> providers;

    @Transactional
    public Factura emitirFacturaElectronica(String facturaId, Long restaurantId) {
        if (restaurantId == null) {
            throw new IllegalStateException("No se pudo identificar el restaurante activo.");
        }
        Restaurant restaurant = restaurantRep.findById(restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurante no encontrado"));

        if (!restaurant.isFeHabilitada()) {
            throw new IllegalStateException("La facturación electrónica no está habilitada para este restaurante. Actívala en Configuración Fiscal.");
        }

        Factura factura = facturaRep.findByIdAndRestaurantId(facturaId, restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada"));

        if (factura.getEstado() != EstadoFacturaDTO.APROBADA) {
            throw new IllegalStateException("Solo se pueden emitir electrónicamente facturas PAGADAS/APROBADAS.");
        }
        if ("ACEPTADA".equalsIgnoreCase(factura.getFeEstado())) {
            throw new IllegalStateException("Esta factura ya fue emitida y aceptada electrónicamente.");
        }

        FacturacionElectronicaProvider provider = resolverProveedor(restaurant.getFeProveedor());
        ResultadoEmisionElectronica res = provider.emitir(factura, restaurant);

        factura.setFeEstado(res.estado());
        factura.setFeCodigoUnico(res.codigoUnico());
        factura.setFeQrContenido(res.qrContenido());
        factura.setFeEnviadaEn(LocalDateTime.now());
        factura.setFeRespuestaProveedor(res.mensajeProveedor());
        return facturaRep.save(factura);
    }

    private FacturacionElectronicaProvider resolverProveedor(String codigo) {
        String buscado = (codigo != null && !codigo.isBlank()) ? codigo.trim().toUpperCase() : "SIMULADO";
        return providers.stream()
                .filter(p -> p.codigoProveedor().equalsIgnoreCase(buscado))
                .findFirst()
                .orElseGet(() -> providers.stream()
                        .filter(p -> "SIMULADO".equalsIgnoreCase(p.codigoProveedor()))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("No hay proveedor de facturación electrónica configurado.")));
    }
}
