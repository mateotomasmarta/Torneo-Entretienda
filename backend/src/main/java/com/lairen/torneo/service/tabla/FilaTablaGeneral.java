package com.lairen.torneo.service.tabla;

import com.lairen.torneo.service.tabla.FilaTabla.FechaDeJugador;
import java.math.BigDecimal;
import java.util.List;

/**
 * Una fila de la tabla general.
 *
 * @param fechasJugadas    fechas en las que el jugador aparece en el standing
 * @param promedioOponente promedio del dato de oponente sobre las fechas que cuentan (null si no hay)
 * @param semanas          detalle por semana, para el perfil (las descartadas se muestran tachadas)
 */
public record FilaTablaGeneral(int posicion, long jugadorId, String nombre, int fechasJugadas, int total,
                               BigDecimal promedioOponente, List<SemanaDeJugador> semanas) {

    /** Cómo le fue al jugador en una semana. */
    public record SemanaDeJugador(int numero, boolean cerrada, int total, List<FechaDeJugador> fechas) {
    }
}
