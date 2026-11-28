package com.lairen.torneo.service.tabla;

import java.math.BigDecimal;

/**
 * Una fila del standing de una fecha, lista para calcular tablas.
 * El jugadorId ya tiene que estar resuelto al jugador destino si hubo un merge (unidoA).
 */
public record ResultadoEnFecha(long jugadorId, int posicion, int puntos, BigDecimal datoOponente) {
}
