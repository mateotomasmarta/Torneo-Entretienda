package com.lairen.torneo.repository;

import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FechaRepository extends JpaRepository<Fecha, Long> {

    Optional<Fecha> findByTid(String tid);

    boolean existsByTid(String tid);

    /** Para el sincronizador: solo se consultan las fechas en curso (RNF-03). */
    List<Fecha> findByEstado(EstadoFecha estado);

    List<Fecha> findBySemanaId(Long semanaId);
}
