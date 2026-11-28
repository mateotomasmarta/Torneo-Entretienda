package com.lairen.torneo.repository;

import com.lairen.torneo.entity.Usuario;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioRepository extends RepositorioBase<Usuario> {

    public UsuarioRepository() {
        super(Usuario.class);
    }

    public Optional<Usuario> buscarPorUsername(String username) {
        return primero(em.createQuery("from Usuario u where u.username = :username", Usuario.class)
                .setParameter("username", username));
    }
}
