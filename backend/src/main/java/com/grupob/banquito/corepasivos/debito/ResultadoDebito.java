package com.grupob.banquito.corepasivos.debito;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ResultadoDebito(
        UUID uuidTransaccion,
        String estado,
        BigDecimal montoSolicitado,
        BigDecimal montoCobradoTotal,
        BigDecimal montoPendiente,
        List<DetalleDebitoResultado> desgloseCobros,
        int proximoReintentoEnMinutos,
        OffsetDateTime fechaHoraProcesamiento) {
}
