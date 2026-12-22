package com.example.rskitchen5.Service;

import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.Restaurant;

public interface FacturacionElectronicaProvider {
    String codigoProveedor();
    ResultadoEmisionElectronica emitir(Factura factura, Restaurant restaurant);
}
