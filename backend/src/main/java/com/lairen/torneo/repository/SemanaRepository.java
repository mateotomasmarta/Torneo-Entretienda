package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Semana;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class SemanaRepository extends RepositorioBase<Semana> {

    public SemanaRepository() {
        super(Semana.class);
    }

    public Optional<Semana> buscarPorNumero(Integer numero) {
        return primero(em.createQuery("from Semana s where s.numero = :numero", Semana.class)
                .setParameter("numero", numero));
    }
}
