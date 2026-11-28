package com.lairen.torneo.service.tabla;

/**
 * Un partido, para el desempate por cara a cara.
 *
 * @param jugadorB null si fue bye
 * @param ganador  null si fue empate o no terminó
 */
public record PartidoParaTabla(long jugadorA, Long jugadorB, Long ganador) {

    /** Si el partido fue entre a y b (en cualquier orden) y ganó a. */
    boolean ganoContra(long a, long b) {
        if (jugadorB == null || ganador == null || ganador != a) {
            return false;
        }
        return (jugadorA == a && jugadorB == b) || (jugadorA == b && jugadorB == a);
    }
}
