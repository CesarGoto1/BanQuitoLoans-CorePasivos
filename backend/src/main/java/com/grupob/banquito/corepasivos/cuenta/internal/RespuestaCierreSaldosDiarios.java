package com.grupob.banquito.corepasivos.cuenta.internal;

import java.time.LocalDate;

public record RespuestaCierreSaldosDiarios(
        LocalDate fecha,
        int cuentasProcesadas,
        int registrosCreados,
        int registrosActualizados) {
}
