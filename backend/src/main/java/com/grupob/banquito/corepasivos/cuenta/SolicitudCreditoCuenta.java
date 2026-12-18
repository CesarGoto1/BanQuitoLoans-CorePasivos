package com.grupob.banquito.corepasivos.cuenta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record SolicitudCreditoCuenta(
        String numeroCuenta,
        String cedulaCliente,
        BigDecimal monto,
        String conceptoMovimiento,
        String numeroOperacion,
        String canal,
        String referencia,
        LocalDate fechaMovimiento,
        OffsetDateTime fechaHoraMovimiento,
        String usuario) {
}
