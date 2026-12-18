package com.grupob.banquito.corepasivos.cuenta;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResultadoSaldoPromedio(
        String cedulaCliente,
        int ventanaDias,
        LocalDate fechaCorte,
        BigDecimal promedioMensual,
        int cuentasEvaluadas) {
}
