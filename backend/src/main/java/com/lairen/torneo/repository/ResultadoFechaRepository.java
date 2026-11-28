package com.lairen.torneo.repository;

import com.lairen.torneo.entity.ResultadoFecha;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ResultadoFechaRepository extends JpaRepository<ResultadoFecha, Long> {

    List<ResultadoFecha> findByFechaIdOrderByPosicion(Long fechaId);

    /** Cada sincronización reemplaza los resultados de la fecha, sin acumular (RF-04). */
    @Modifying
    @Query("delete from ResultadoFecha r where r.fecha.id = :fechaId")
    int borrarPorFecha(Long fechaId);
}
