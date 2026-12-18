package com.grupob.banquito.corepasivos.cuenta.internal;

public enum ConceptoMovimiento {
    DEPOSITO(true, false),
    RETIRO(false, false),
    DESEMBOLSO(true, true),
    COBRO_CUOTA(false, true),
    DEVOLUCION_SOBREPAGO(true, true);

    private final boolean credito;
    private final boolean requiereNumeroOperacion;

    ConceptoMovimiento(boolean credito, boolean requiereNumeroOperacion) {
        this.credito = credito;
        this.requiereNumeroOperacion = requiereNumeroOperacion;
    }

    public boolean esCredito() {
        return credito;
    }

    public boolean requiereNumeroOperacion() {
        return requiereNumeroOperacion;
    }
}
