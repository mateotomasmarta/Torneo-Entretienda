package com.lairen.torneo.dto.publico;

import java.math.BigDecimal;
import java.util.List;

/**
 * Una fecha con su standing de TopDeck tal cual y sus rondas (vista "en vivo" si está en curso).
 *
 * @param rondaActual número de la última ronda con partidos (null si todavía no hay)
 * @param premios     los premios por puesto que cargó la tienda (vacío si no cargó)
 */
public record FechaDetalleResponse(FechaPublicaResponse fecha, Integer rondaActual, List<FilaStanding> standing,
                                   List<Ronda> rondas, List<PremioResponse> premios) {

    /**
     * @param datoOponente opponentWinRate de TopDeck (0 a 1)
     * @param record       récord en esta fecha
     */
    public record FilaStanding(int posicion, JugadorRef jugador, int puntos, BigDecimal datoOponente, Balance record) {
    }

    /** @param etiqueta como la llama TopDeck: "1", "2"... o "Top 8", "Finals" */
    public record Ronda(int ronda, String etiqueta, List<PartidoResponse> partidos) {
    }
}
