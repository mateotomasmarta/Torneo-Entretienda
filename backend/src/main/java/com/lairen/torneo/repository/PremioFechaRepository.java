package com.lairen.torneo.repository;

import com.lairen.torneo.entity.PremioFecha;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class PremioFechaRepository extends RepositorioBase<PremioFecha> {

    public PremioFechaRepository() {
        super(PremioFecha.class);
    }

    /** Premios de una fecha, del 1° en adelante. */
    public List<PremioFecha> listarPorFecha(Long fechaId) {
        return em.createQuery("from PremioFecha p where p.fecha.id = :fechaId order by p.posicion", PremioFecha.class)
                .setParameter("fechaId", fechaId)
                .getResultList();
    }

    public int borrarPorFecha(Long fechaId) {
        return em.createQuery("delete from PremioFecha p where p.fecha.id = :fechaId")
                .setParameter("fechaId", fechaId)
                .executeUpdate();
    }
}
