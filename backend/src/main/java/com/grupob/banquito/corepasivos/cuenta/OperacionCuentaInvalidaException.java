package com.grupob.banquito.corepasivos.cuenta;

public class OperacionCuentaInvalidaException extends RuntimeException {

    public OperacionCuentaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
