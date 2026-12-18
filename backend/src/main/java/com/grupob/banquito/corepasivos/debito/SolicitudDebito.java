package com.grupob.banquito.corepasivos.debito;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SolicitudDebito(
        String idempotenciaKey,
        String numeroOperacion,
        String cedulaCliente,
        String numeroCuentaPrincipal,
        BigDecimal montoSolicitado,
        boolean permitirDebitoParcial,
        boolean permitirBarridoMulticuenta,
        LocalDate fechaNegocio,
        String usuario) {
}
