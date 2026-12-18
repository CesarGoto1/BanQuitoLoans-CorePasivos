package com.grupob.banquito.corepasivos.cuenta.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RespuestaMovimiento(
        Integer idMovimiento,
        UUID uuidTransaccion,
        String numeroCuenta,
        String tipoMovimiento,
        String conceptoMovimiento,
        BigDecimal montoMovimiento,
        BigDecimal saldoPosterior,
        LocalDate fechaMovimiento,
        OffsetDateTime fechaHoraMovimiento,
        String numeroOperacion,
        String canal,
        String referencia) {

    public static RespuestaMovimiento desde(Movimiento movimiento) {
        return new RespuestaMovimiento(
                movimiento.getIdMovimiento(),
                movimiento.getUuidTransaccion(),
                movimiento.getCuenta().getNumeroCuenta(),
                movimiento.getTipoMovimiento().name(),
                movimiento.getConceptoMovimiento().name(),
                movimiento.getMontoMovimiento(),
                movimiento.getSaldoPosterior(),
                movimiento.getFechaMovimiento(),
                movimiento.getFechaHoraMovimiento(),
                movimiento.getNumeroOperacion(),
                movimiento.getCanal() == null ? null : movimiento.getCanal().name(),
                movimiento.getReferencia());
    }
}
