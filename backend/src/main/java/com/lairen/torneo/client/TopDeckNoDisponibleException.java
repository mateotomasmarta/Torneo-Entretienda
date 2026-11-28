package com.lairen.torneo.client;

/** TopDeck respondió un error 5xx. Es transitorio: se reintenta con backoff. */
public class TopDeckNoDisponibleException extends RuntimeException {

    public TopDeckNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
