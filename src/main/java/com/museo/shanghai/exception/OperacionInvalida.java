package com.museo.shanghai.exception;

public class OperacionInvalida extends RuntimeException {
    public OperacionInvalida(String mensaje) {
        super(mensaje);
    }
}
