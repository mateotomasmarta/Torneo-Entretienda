package com.lairen.torneo.dto.publico;

import java.time.Instant;
import java.util.List;

/**
 * Inscriptos a una fecha próxima, según TopDeck.
 *
 * @param cantidad    cuántos hay
 * @param inscriptos  ordenados por nombre
 * @param actualizado cuándo se le preguntó a TopDeck (la lista se guarda un minuto)
 */
public record InscriptosResponse(int cantidad, List<Inscripto> inscriptos, Instant actualizado) {

    /**
     * @param nombre  como figura en TopDeck
     * @param jugador el jugador del torneo (su principal, si la cuenta fue unida), o null si todavía no jugó ninguna fecha
     */
    public record Inscripto(String nombre, JugadorRef jugador) {
    }
}
