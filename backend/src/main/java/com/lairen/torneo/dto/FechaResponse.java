package com.lairen.torneo.dto;

import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.Usuario;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Una fecha, como la devuelve la API.
 *
 * @param tid        null si la fecha es NO_JUGADA
 * @param definitiva true cuando ya tuvo su sincronización final
 * @param cargadaPor usuario que la cargó (null si no se sabe); a un usuario de tienda, en lugar del
 *                   nombre de un admin se le muestra "Admin" (ver {@link #paraTienda})
 */
public record FechaResponse(long id, String tid, long tiendaId, String tienda, int semana, LocalDate dia,
                            Instant inicio, EstadoFecha estado, boolean definitiva,
                            Instant ultimaSincronizacion, String cargadaPor) {

    /** La fecha tiene que venir con tienda, semana y cargadaPor ya cargados (FechaRepository.buscarConDetalle). */
    public static FechaResponse de(Fecha f) {
        return de(f, f.getCargadaPor() == null ? null : f.getCargadaPor().getUsername());
    }

    /**
     * Para el panel de una tienda: no muestra el nombre de usuario de los admins (sería la mitad de lo
     * que hace falta para intentar entrar como admin).
     */
    public static FechaResponse paraTienda(Fecha f) {
        Usuario quien = f.getCargadaPor();
        return de(f, quien == null ? null : quien.esAdmin() ? NOMBRE_ADMIN : quien.getUsername());
    }

    /** Lo que ve una tienda cuando la fecha la cargó un admin. */
    public static final String NOMBRE_ADMIN = "Admin";

    private static FechaResponse de(Fecha f, String cargadaPor) {
        return new FechaResponse(f.getId(), f.getTid(), f.getTienda().getId(), f.getTienda().getNombre(),
                f.getSemana().getNumero(), f.getDia(), f.getInicio(), f.getEstado(), f.isDefinitiva(),
                f.getUltimaSincronizacion(), cargadaPor);
    }
}
