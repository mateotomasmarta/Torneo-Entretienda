package com.lairen.torneo.client;

import lombok.Getter;

/** TopDeck respondió 429 (límite por minuto o diario superado). Se reintenta con backoff. */
@Getter
public class TopDeckLimiteException extends RuntimeException {

    /** Segundos que TopDeck pide esperar (header Retry-After), o null si no lo mandó. */
    private final Long retryAfterSegundos;

    public TopDeckLimiteException(Long retryAfterSegundos) {
        super("TopDeck: límite de pedidos superado (429)"
                + (retryAfterSegundos != null ? ", reintentar en " + retryAfterSegundos + " s" : ""));
        this.retryAfterSegundos = retryAfterSegundos;
    }
}
