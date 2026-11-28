package com.lairen.torneo.service.tabla;

import java.util.List;

/**
 * Una semana para la tabla general.
 *
 * @param cerrada true cuando tiene una fecha por tienda y todas están resueltas
 *                (terminadas con su sincronización final, o no jugadas). Solo entonces se descarta.
 * @param fechas  fechas de la semana en orden cronológico. Una fecha no jugada va con el
 *                standing vacío: vale 0 para todos.
 */
public record SemanaParaTabla(int numero, boolean cerrada, List<FechaParaTabla> fechas) {
}
