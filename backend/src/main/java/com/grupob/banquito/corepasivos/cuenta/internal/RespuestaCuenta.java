package com.grupob.banquito.corepasivos.cuenta.internal;

import com.grupob.banquito.corepasivos.cuenta.ResumenCuenta;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RespuestaCuenta(
        Integer idCuenta,
        String numeroCuenta,
        String tipoCuenta,
        BigDecimal saldoCuenta,
        LocalDate fechaApertura,
        String estadoCuenta) {

    public static RespuestaCuenta desde(ResumenCuenta resumen) {
        return new RespuestaCuenta(
                resumen.idCuenta(),
                resumen.numeroCuenta(),
                resumen.tipoCuenta(),
                resumen.saldoCuenta(),
                resumen.fechaApertura(),
                resumen.estadoCuenta());
    }

    public static RespuestaCuenta desde(Cuenta cuenta) {
        return new RespuestaCuenta(
                cuenta.getIdCuenta(),
                cuenta.getNumeroCuenta(),
                cuenta.getTipoCuenta().name(),
                cuenta.getSaldoCuenta(),
                cuenta.getFechaApertura(),
                cuenta.getEstadoCuenta().name());
    }
}
