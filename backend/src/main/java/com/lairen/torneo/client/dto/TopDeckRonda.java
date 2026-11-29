package com.lairen.torneo.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Una ronda de GET /v2/tournaments/{TID}.
 *
 * @param round número de ronda suiza ("1", "2"...) o etiqueta de playoff ("Top 8", "Finals").
 *              TopDeck manda número o texto: se recibe siempre como texto.
 */
public record TopDeckRonda(String round, List<Mesa> tables) {

    public TopDeckRonda {
        tables = tables == null ? List.of() : tables;
    }

    /**
     * Una mesa (partido) de la ronda.
     *
     * @param table    número de mesa, o "Byes" para la mesa de byes
     * @param winnerId ID del ganador, "Draw" si fue empate, o null si no terminó
     * @param status      "Completed", "Active" o "Bye"
     * @param winnerGames games del ganador (1 contra 1); null en empates, byes o sin terminar
     * @param loserGames  games del perdedor
     */
    public record Mesa(
            String table,
            List<JugadorMesa> players,
            String winner,
            @JsonProperty("winner_id") String winnerId,
            String status,
            @JsonProperty("winner_games") Integer winnerGames,
            @JsonProperty("loser_games") Integer loserGames) {

        public static final String EMPATE = "Draw";
        public static final String ESTADO_BYE = "Bye";
        public static final String ESTADO_TERMINADA = "Completed";

        public Mesa {
            players = players == null ? List.of() : players;
        }

        /** Mesa sin datos de games. */
        public Mesa(String table, List<JugadorMesa> players, String winner, String winnerId, String status) {
            this(table, players, winner, winnerId, status, null, null);
        }

        /** Número de mesa, o null si no es un número (por ejemplo, "Byes"). */
        public Integer numeroDeMesa() {
            try {
                return table == null ? null : Integer.valueOf(table.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }

        public boolean esBye() {
            return ESTADO_BYE.equals(status);
        }

        public boolean esEmpate() {
            return EMPATE.equals(winnerId);
        }

        public boolean terminada() {
            return ESTADO_TERMINADA.equals(status);
        }
    }

    public record JugadorMesa(String name, String id) {
    }
}
