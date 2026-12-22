package com.example.rskitchen5.Service;

public record ResultadoEmisionElectronica(
        boolean aceptada,
        String estado,
        String codigoUnico,
        String qrContenido,
        String mensajeProveedor
) {}
