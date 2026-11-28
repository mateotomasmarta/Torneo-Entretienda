package com.lairen.torneo.repository;

import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.entity.Tienda;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TiendaRepository extends JpaRepository<Tienda, Long> {

    Optional<Tienda> findByRegla(ReglaEnum regla);
}
