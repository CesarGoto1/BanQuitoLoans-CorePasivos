package com.grupob.banquito.corepasivos.debito;

public class IdempotenciaDebitoConflictoException extends RuntimeException {

    public IdempotenciaDebitoConflictoException(String mensaje) {
        super(mensaje);
    }
}
