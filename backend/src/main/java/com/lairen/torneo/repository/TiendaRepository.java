package com.lairen.torneo.repository;

import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.entity.Tienda;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class TiendaRepository extends RepositorioBase<Tienda> {

    public TiendaRepository() {
        super(Tienda.class);
    }

    public Optional<Tienda> buscarPorRegla(ReglaEnum regla) {
        return primero(em.createQuery("from Tienda t where t.regla = :regla", Tienda.class)
                .setParameter("regla", regla));
    }
}
