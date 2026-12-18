package com.grupob.banquito.corepasivos.cuenta.internal;

import com.grupob.banquito.corepasivos.cuenta.ResultadoSaldoPromedio;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RespuestaSaldoPromedio(
        String cedulaCliente,
        int ventanaDias,
        LocalDate fechaCorte,
        BigDecimal promedioMensual,
        int cuentasEvaluadas) {

    public static RespuestaSaldoPromedio desde(ResultadoSaldoPromedio resultado) {
        return new RespuestaSaldoPromedio(
                resultado.cedulaCliente(),
                resultado.ventanaDias(),
                resultado.fechaCorte(),
                resultado.promedioMensual(),
                resultado.cuentasEvaluadas());
    }
}
