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
     * @param status   "Completed", "Active" o "Bye"
     */
    public record Mesa(
            String table,
            List<JugadorMesa> players,
            String winner,
            @JsonProperty("winner_id") String winnerId,
            String status) {

        public static final String EMPATE = "Draw";
        public static final String ESTADO_BYE = "Bye";
        public static final String ESTADO_TERMINADA = "Completed";

        public Mesa {
            players = players == null ? List.of() : players;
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
