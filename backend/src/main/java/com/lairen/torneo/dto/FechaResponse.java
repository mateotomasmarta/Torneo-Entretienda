package com.lairen.torneo.dto;

import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Una fecha, como la devuelve la API.
 *
 * @param tid        null si la fecha es NO_JUGADA
 * @param definitiva true cuando ya tuvo su sincronización final
 * @param cargadaPor usuario admin que la cargó (null si no se sabe)
 */
public record FechaResponse(long id, String tid, long tiendaId, String tienda, int semana, LocalDate dia,
                            Instant inicio, EstadoFecha estado, boolean definitiva,
                            Instant ultimaSincronizacion, String cargadaPor) {

    /** La fecha tiene que venir con tienda, semana y cargadaPor ya cargados (FechaRepository.buscarConDetalle). */
    public static FechaResponse de(Fecha f) {
        return new FechaResponse(f.getId(), f.getTid(), f.getTienda().getId(), f.getTienda().getNombre(),
                f.getSemana().getNumero(), f.getDia(), f.getInicio(), f.getEstado(), f.isDefinitiva(),
                f.getUltimaSincronizacion(), f.getCargadaPor() == null ? null : f.getCargadaPor().getUsername());
    }
}
