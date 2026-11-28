package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Partido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PartidoRepository extends JpaRepository<Partido, Long> {

    List<Partido> findByFechaIdOrderByRonda(Long fechaId);

    /** Cada sincronización reemplaza los partidos de la fecha, sin acumular (RF-04). */
    @Modifying
    @Query("delete from Partido p where p.fecha.id = :fechaId")
    int borrarPorFecha(Long fechaId);
}
