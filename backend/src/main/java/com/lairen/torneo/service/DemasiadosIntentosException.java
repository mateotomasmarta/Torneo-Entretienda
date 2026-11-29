package com.lairen.torneo.service;

/** Se superó el límite de intentos de login por minuto (protección contra fuerza bruta). La API responde 429. */
public class DemasiadosIntentosException extends RuntimeException {

    public DemasiadosIntentosException() {
        super("Demasiados intentos de login. Probá de nuevo en un minuto.");
    }
}
