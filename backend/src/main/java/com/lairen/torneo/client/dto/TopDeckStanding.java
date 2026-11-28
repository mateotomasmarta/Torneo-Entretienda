package com.lairen.torneo.client.dto;

import java.math.BigDecimal;

/**
 * Una fila del standing. Los jugadores que no llegan al mínimo de partidas
 * no aparecen (RES-07).
 *
 * @param standing        posición
 * @param id              ID del jugador en TopDeck
 * @param points          puntos (los pone TopDeck, el sistema nunca los edita)
 * @param opponentWinRate dato de oponente para desempatar, de 0 a 1
 */
public record TopDeckStanding(
        Integer standing,
        String name,
        String id,
        Integer points,
        BigDecimal winRate,
        BigDecimal opponentWinRate) {
}
