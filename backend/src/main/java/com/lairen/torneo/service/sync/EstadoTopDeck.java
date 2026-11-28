package com.lairen.torneo.service.sync;

import com.lairen.torneo.client.TopDeckException;
import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.entity.EstadoFecha;

/** Traduce el status de /info al estado de la fecha (RF-03). */
public final class EstadoTopDeck {

    private EstadoTopDeck() {
    }

    public static EstadoFecha aEstadoFecha(String status) {
        if (status == null) {
            throw new TopDeckException("TopDeck no informó el estado del torneo");
        }
        return switch (status) {
            case TopDeckInfo.NO_EMPEZADO -> EstadoFecha.PROXIMA;
            case TopDeckInfo.EN_CURSO -> EstadoFecha.EN_CURSO;
            case TopDeckInfo.TERMINADO -> EstadoFecha.TERMINADA;
            default -> throw new TopDeckException("Estado de TopDeck desconocido: " + status);
        };
    }
}
