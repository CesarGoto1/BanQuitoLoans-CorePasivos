package com.grupob.banquito.corepasivos.cuenta.internal;

import java.math.BigDecimal;
import java.util.UUID;

public record RespuestaAcreditacionDesembolso(
        UUID uuidInstruccion,
        UUID uuidTransaccion,
        String referencia,
        String numeroOperacion,
        String numeroCuentaDestino,
        BigDecimal monto,
        String estado,
        boolean repetido) {
}
