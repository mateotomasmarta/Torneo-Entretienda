package com.lairen.torneo.dto.publico;

import java.util.List;

/**
 * Historial entre dos jugadores. Los partidos están vistos desde "jugador".
 */
public record CaraACaraResponse(Lado jugador, Lado rival, int empates, List<PartidoJugadorResponse> partidos) {

    /**
     * @param victorias       victorias contra el otro
     * @param posicionGeneral null si no está en la tabla general
     */
    public record Lado(JugadorRef jugador, int victorias, Integer posicionGeneral, int totalGeneral) {
    }
}
