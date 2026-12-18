package com.grupob.banquito.corepasivos.cuenta;

public class CuentaNoActivaException extends RuntimeException {

    public CuentaNoActivaException(String mensaje) {
        super(mensaje);
    }
}
