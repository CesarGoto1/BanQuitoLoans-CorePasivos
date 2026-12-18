package com.grupob.banquito.corepasivos.cuenta;

import java.math.BigDecimal;
import java.util.UUID;

public record ResultadoMovimiento(
        Integer idMovimiento,
        Integer idCuenta,
        String numeroCuenta,
        UUID uuidTransaccion,
        BigDecimal montoAplicado,
        BigDecimal saldoPosterior) {
}
