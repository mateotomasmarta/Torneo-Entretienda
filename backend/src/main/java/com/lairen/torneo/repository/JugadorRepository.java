package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Jugador;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JugadorRepository extends RepositorioBase<Jugador> {

    public JugadorRepository() {
        super(Jugador.class);
    }

    public Optional<Jugador> buscarPorTopdeckId(String topdeckId) {
        return primero(em.createQuery("from Jugador j where j.topdeckId = :topdeckId", Jugador.class)
                .setParameter("topdeckId", topdeckId));
    }
}
