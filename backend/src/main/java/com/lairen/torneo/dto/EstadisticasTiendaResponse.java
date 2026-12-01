package com.lairen.torneo.dto;

import com.lairen.torneo.dto.publico.JugadorRef;
import java.time.LocalDate;
import java.util.List;

/**
 * Estadísticas de una tienda. Cuenta personas, no cuentas: las cuentas unidas van como su principal.
 *
 * @param fechasJugadas      fechas con resultados (terminadas o en curso)
 * @param fechasNoJugadas    semanas en que la tienda no hizo su fecha
 * @param jugadoresDistintos cuántas personas jugaron al menos una fecha en la tienda
 * @param asistenciaPromedio jugadores por fecha, con un decimal (0 si todavía no hay fechas)
 * @param asistenciaMaxima   la fecha con más jugadores (0 si todavía no hay fechas)
 * @param asistencia         cada fecha jugada, de la más vieja a la más nueva
 * @param habituales         los que más fechas jugaron en la tienda (hasta 10)
 */
public record EstadisticasTiendaResponse(int fechasJugadas, int fechasNoJugadas, int jugadoresDistintos,
                                         double asistenciaPromedio, int asistenciaMaxima,
                                         List<AsistenciaFecha> asistencia, List<Habitual> habituales) {

    /** @param nuevos los que jugaron en la tienda por primera vez en esa fecha */
    public record AsistenciaFecha(long fechaId, int semana, LocalDate dia, int jugadores, int nuevos) {
    }

    public record Habitual(JugadorRef jugador, int fechas) {
    }
}
