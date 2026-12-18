package com.grupob.banquito.corepasivos.debito.internal;

import com.grupob.banquito.corepasivos.debito.ResultadoDebito;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record RespuestaDebitoRest(
        UUID uuidTransaccion,
        String estado,
        BigDecimal montoSolicitado,
        BigDecimal montoCobradoTotal,
        BigDecimal montoPendiente,
        List<DesgloseCobroRest> desgloseCobros,
        int proximoReintentoEnMinutos,
        OffsetDateTime fechaHoraProcesamiento) {

    public static RespuestaDebitoRest desde(ResultadoDebito resultado) {
        List<DesgloseCobroRest> desglose = resultado.desgloseCobros().stream()
                .map(DesgloseCobroRest::desde)
                .toList();
        return new RespuestaDebitoRest(
                resultado.uuidTransaccion(),
                resultado.estado(),
                resultado.montoSolicitado(),
                resultado.montoCobradoTotal(),
                resultado.montoPendiente(),
                desglose,
                resultado.proximoReintentoEnMinutos(),
                resultado.fechaHoraProcesamiento());
    }
}
