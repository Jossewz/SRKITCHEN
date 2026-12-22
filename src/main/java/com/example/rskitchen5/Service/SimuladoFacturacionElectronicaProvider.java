package com.example.rskitchen5.Service;

import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Restaurant;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

@Component
public class SimuladoFacturacionElectronicaProvider implements FacturacionElectronicaProvider {

    @Override
    public String codigoProveedor() {
        return "SIMULADO";
    }

    @Override
    public ResultadoEmisionElectronica emitir(Factura factura, Restaurant restaurant) {
        String pais = restaurant.getPais() != null ? restaurant.getPais().toUpperCase() : "CO";
        String idFiscal = restaurant.getIdentificacionFiscal() != null ? restaurant.getIdentificacionFiscal() : "000000000";
        String fecha = factura.getFecha() != null
                ? factura.getFecha().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                : "";
        String seed = pais + "|" + idFiscal + "|" + factura.getFolioVisible() + "|"
                + factura.getSubtotal() + "|" + factura.getImpuestoMonto() + "|"
                + factura.getTotal() + "|" + fecha + "|" + restaurant.getFeAmbiente();

        if ("ES".equals(pais)) {
            String huella = shaHex(seed, "SHA-256").toUpperCase();
            String qr = "https://prewww2.aeat.es/wlpl/TIKE-CONT/ValidarQR?nif=" + idFiscal
                    + "&numserie=" + factura.getFolioVisible()
                    + "&importe=" + String.format("%.2f", factura.getTotal())
                    + "&huella=" + huella.substring(0, 16);
            return new ResultadoEmisionElectronica(
                    true,
                    "ACEPTADA",
                    huella,
                    qr,
                    "SIMULACIÓN VeriFactu (" + restaurant.getFeAmbiente() + "): Huella generada correctamente. No enviada a AEAT."
            );
        }

        // Colombia (DIAN) y demás países: formato CUFE (SHA-384 hex)
        String cufe = shaHex(seed, "SHA-384");
        String qr = "https://catalogo-vpfe.dian.gov.co/document/searchqr?documentkey=" + cufe;
        return new ResultadoEmisionElectronica(
                true,
                "ACEPTADA",
                cufe,
                qr,
                "SIMULACIÓN DIAN (" + restaurant.getFeAmbiente() + "): CUFE generado correctamente. No enviada a DIAN."
        );
    }

    private String shaHex(String input, String algorithm) {
        try {
            MessageDigest md = MessageDigest.getInstance(algorithm);
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo criptográfico no disponible: " + algorithm, e);
        }
    }
}
