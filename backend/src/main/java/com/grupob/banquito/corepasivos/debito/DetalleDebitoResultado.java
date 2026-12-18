package com.grupob.banquito.corepasivos.debito;

import java.math.BigDecimal;
import java.util.UUID;

public record DetalleDebitoResultado(
        String numeroCuenta,
        BigDecimal montoCobrado,
        String tipo,
        UUID uuidMovimiento) {
}
