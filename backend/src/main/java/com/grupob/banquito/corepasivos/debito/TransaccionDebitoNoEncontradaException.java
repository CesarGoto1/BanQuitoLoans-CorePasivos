package com.grupob.banquito.corepasivos.debito;

public class TransaccionDebitoNoEncontradaException extends RuntimeException {

    public TransaccionDebitoNoEncontradaException(String mensaje) {
        super(mensaje);
    }
}
