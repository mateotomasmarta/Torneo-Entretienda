package com.lairen.torneo.repository;

import com.lairen.torneo.entity.ResultadoFecha;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class ResultadoFechaRepository extends RepositorioBase<ResultadoFecha> {

    public ResultadoFechaRepository() {
        super(ResultadoFecha.class);
    }

    /** Standing de una fecha, con el jugador ya cargado. */
    public List<ResultadoFecha> listarPorFecha(Long fechaId) {
        return em.createQuery("""
                        from ResultadoFecha r
                        join fetch r.jugador
                        where r.fecha.id = :fechaId
                        order by r.posicion""", ResultadoFecha.class)
                .setParameter("fechaId", fechaId)
                .getResultList();
    }

    /** Resultados de varias fechas de una vez (para armar las tablas). */
    public List<ResultadoFecha> listarPorFechas(Collection<Long> fechaIds) {
        if (fechaIds.isEmpty()) {
            return List.of();
        }
        return em.createQuery("from ResultadoFecha r where r.fecha.id in :fechaIds", ResultadoFecha.class)
                .setParameter("fechaIds", fechaIds)
                .getResultList();
    }

    /** Cada sincronización reemplaza los resultados de la fecha, sin acumular (RF-04). */
    public int borrarPorFecha(Long fechaId) {
        return em.createQuery("delete from ResultadoFecha r where r.fecha.id = :fechaId")
                .setParameter("fechaId", fechaId)
                .executeUpdate();
    }
}
