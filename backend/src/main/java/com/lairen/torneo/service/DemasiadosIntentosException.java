package com.lairen.torneo.service;

import java.time.Duration;

/** Se superó un límite de pedidos (login o API, contra la fuerza bruta y el abuso). La API responde 429. */
public class DemasiadosIntentosException extends RuntimeException {

    /** Para el header Retry-After. */
    private final long segundos;

    public DemasiadosIntentosException(String mensaje, Duration esperar) {
        super(mensaje);
        this.segundos = Math.max(1, esperar.toSeconds());
    }

    public long getSegundos() {
        return segundos;
    }
}
