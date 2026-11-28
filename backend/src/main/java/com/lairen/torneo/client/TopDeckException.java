package com.lairen.torneo.client;

/**
 * Error al hablar con TopDeck que NO se reintenta
 * (por ejemplo, API key inválida o permisos insuficientes).
 */
public class TopDeckException extends RuntimeException {

    public TopDeckException(String mensaje) {
        super(mensaje);
    }
}
