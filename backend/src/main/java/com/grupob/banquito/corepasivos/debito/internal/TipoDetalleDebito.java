package com.grupob.banquito.corepasivos.debito.internal;

public enum TipoDetalleDebito {
    PRINCIPAL("PRINCIPAL"),
    SECUNDARIA("BARRIDO_SECUNDARIA");

    private final String codigoRest;

    TipoDetalleDebito(String codigoRest) {
        this.codigoRest = codigoRest;
    }

    public String codigoRest() {
        return codigoRest;
    }
}
