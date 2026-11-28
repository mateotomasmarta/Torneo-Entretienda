package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Semana;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SemanaRepository extends JpaRepository<Semana, Long> {

    Optional<Semana> findByNumero(Integer numero);
}
