package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Jugador;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JugadorRepository extends RepositorioBase<Jugador> {

    public JugadorRepository() {
        super(Jugador.class);
    }

    /** Jugadores que están unidos a este (merge). */
    public List<Jugador> listarUnidosA(Long jugadorId) {
        return em.createQuery("from Jugador j where j.unidoA.id = :id order by j.id", Jugador.class)
                .setParameter("id", jugadorId)
                .getResultList();
    }

    public Optional<Jugador> buscarPorTopdeckId(String topdeckId) {
        return primero(em.createQuery("from Jugador j where j.topdeckId = :topdeckId", Jugador.class)
                .setParameter("topdeckId", topdeckId));
    }
}
