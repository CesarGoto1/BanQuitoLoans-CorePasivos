package com.grupob.banquito.corepasivos.cuenta;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResumenCuenta(
        Integer idCuenta,
        Integer idCliente,
        String cedulaCliente,
        String numeroCuenta,
        String tipoCuenta,
        BigDecimal saldoCuenta,
        LocalDate fechaApertura,
        String estadoCuenta) {
}
