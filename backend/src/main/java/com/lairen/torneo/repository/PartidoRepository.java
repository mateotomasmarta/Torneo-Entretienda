package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Partido;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class PartidoRepository extends RepositorioBase<Partido> {

    public PartidoRepository() {
        super(Partido.class);
    }

    /** Partidos de una fecha por ronda, con los jugadores ya cargados. */
    public List<Partido> listarPorFecha(Long fechaId) {
        return em.createQuery("""
                        from Partido p
                        join fetch p.jugadorA
                        left join fetch p.jugadorB
                        left join fetch p.ganador
                        where p.fecha.id = :fechaId
                        order by p.ronda, p.id""", Partido.class)
                .setParameter("fechaId", fechaId)
                .getResultList();
    }

    /**
     * Todos los partidos en los que jugó alguna de estas cuentas (un jugador y las unidas a él),
     * con fecha, tienda, semana y jugadores ya cargados. Lo más reciente primero.
     */
    public List<Partido> listarDeJugadores(Collection<Long> jugadorIds) {
        if (jugadorIds.isEmpty()) {
            return List.of();
        }
        return em.createQuery("""
                        from Partido p
                        join fetch p.fecha f
                        join fetch f.tienda
                        join fetch f.semana s
                        join fetch p.jugadorA a
                        left join fetch p.jugadorB b
                        left join fetch p.ganador
                        where a.id in :ids or b.id in :ids
                        order by s.numero desc, f.dia desc nulls last, f.id desc, p.ronda desc, p.id""", Partido.class)
                .setParameter("ids", jugadorIds)
                .getResultList();
    }

    /** Partidos de varias fechas de una vez (para el cara a cara de las tablas). */
    public List<Partido> listarPorFechas(Collection<Long> fechaIds) {
        if (fechaIds.isEmpty()) {
            return List.of();
        }
        return em.createQuery("from Partido p where p.fecha.id in :fechaIds", Partido.class)
                .setParameter("fechaIds", fechaIds)
                .getResultList();
    }

    /** Cada sincronización reemplaza los partidos de la fecha, sin acumular (RF-04). */
    public int borrarPorFecha(Long fechaId) {
        return em.createQuery("delete from Partido p where p.fecha.id = :fechaId")
                .setParameter("fechaId", fechaId)
                .executeUpdate();
    }
}
