package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Jugador;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {

    Optional<Jugador> findByTopdeckId(String topdeckId);
}
