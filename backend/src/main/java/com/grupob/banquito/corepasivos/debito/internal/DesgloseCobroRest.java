package com.grupob.banquito.corepasivos.debito.internal;

import com.grupob.banquito.corepasivos.debito.DetalleDebitoResultado;
import java.math.BigDecimal;

public record DesgloseCobroRest(
        String cuenta,
        BigDecimal montoCobrado,
        String tipo) {

    public static DesgloseCobroRest desde(DetalleDebitoResultado detalle) {
        String tipoProyectado = TipoDetalleDebito.SECUNDARIA.name().equals(detalle.tipo())
                ? TipoDetalleDebito.SECUNDARIA.codigoRest()
                : detalle.tipo();
        return new DesgloseCobroRest(
                detalle.numeroCuenta(),
                detalle.montoCobrado(),
                tipoProyectado);
    }
}
