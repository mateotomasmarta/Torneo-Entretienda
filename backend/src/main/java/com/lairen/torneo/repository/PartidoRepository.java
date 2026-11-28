package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Partido;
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

    /** Cada sincronización reemplaza los partidos de la fecha, sin acumular (RF-04). */
    public int borrarPorFecha(Long fechaId) {
        return em.createQuery("delete from Partido p where p.fecha.id = :fechaId")
                .setParameter("fechaId", fechaId)
                .executeUpdate();
    }
}
