package com.lairen.torneo.client.dto;

import java.util.List;

/** Respuesta de GET /v2/tournaments/{TID}: datos, standings y rondas en una sola llamada. */
public record TopDeckTorneo(
        TopDeckDatos data,
        List<TopDeckStanding> standings,
        List<TopDeckRonda> rounds) {

    public TopDeckTorneo {
        standings = standings == null ? List.of() : standings;
        rounds = rounds == null ? List.of() : rounds;
    }

    public record TopDeckDatos(String tid, String name, String game, String format, Long startDate) {
    }
}
