package com.grupob.banquito.corepasivos.cuenta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record SolicitudDebitoCuenta(
        Integer idCuenta,
        BigDecimal monto,
        String conceptoMovimiento,
        String numeroOperacion,
        String canal,
        String referencia,
        LocalDate fechaMovimiento,
        OffsetDateTime fechaHoraMovimiento,
        String usuario) {
}
