package com.lairen.torneo.service;

/** El pedido no se puede cumplir por un dato del usuario (link inválido, fecha repetida...). La API lo devuelve como 400. */
public class DatoInvalidoException extends RuntimeException {

    public DatoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
