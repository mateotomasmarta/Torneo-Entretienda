package com.lairen.torneo.dto.publico;

/**
 * Balance (récord) de partidos: victorias, derrotas y empates. Los byes van aparte (no cuentan como victoria
 * para el porcentaje) y los partidos en juego no cuentan.
 */
public record Balance(int victorias, int derrotas, int empates, int byes) {

    public static final Balance VACIO = new Balance(0, 0, 0, 0);

    public Balance sumar(ResultadoPartido resultado) {
        return switch (resultado) {
            case VICTORIA -> new Balance(victorias + 1, derrotas, empates, byes);
            case DERROTA -> new Balance(victorias, derrotas + 1, empates, byes);
            case EMPATE -> new Balance(victorias, derrotas, empates + 1, byes);
            case BYE -> new Balance(victorias, derrotas, empates, byes + 1);
            case EN_JUEGO -> this;
        };
    }

    /** Porcentaje de victorias sobre partidos jugados (sin byes), de 0 a 100; null si no jugó ninguno. */
    public Double porcentajeVictorias() {
        int jugados = victorias + derrotas + empates;
        return jugados == 0 ? null : Math.round(victorias * 1000.0 / jugados) / 10.0;
    }
}
