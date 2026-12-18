package com.grupob.banquito.corepasivos.debito;

public class DebitoInvalidoException extends RuntimeException {

    public DebitoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
