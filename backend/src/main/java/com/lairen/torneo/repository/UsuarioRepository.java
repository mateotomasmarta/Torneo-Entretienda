package com.lairen.torneo.repository;

import com.lairen.torneo.entity.RolUsuario;
import com.lairen.torneo.entity.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioRepository extends RepositorioBase<Usuario> {

    public UsuarioRepository() {
        super(Usuario.class);
    }

    /** Con su tienda ya cargada (si es de tienda). */
    public Optional<Usuario> buscarPorUsername(String username) {
        return primero(em.createQuery("from Usuario u left join fetch u.tienda where u.username = :username", Usuario.class)
                .setParameter("username", username));
    }

    /** Con su tienda ya cargada (si es de tienda). */
    public Optional<Usuario> buscarConTienda(Long id) {
        return primero(em.createQuery("from Usuario u left join fetch u.tienda where u.id = :id", Usuario.class)
                .setParameter("id", id));
    }

    public List<Usuario> listarAdmins() {
        return em.createQuery("from Usuario u where u.rol = :rol", Usuario.class)
                .setParameter("rol", RolUsuario.ADMIN)
                .getResultList();
    }

    /** Usuarios de tienda, por tienda y nombre. */
    public List<Usuario> listarDeTiendas() {
        return em.createQuery("""
                        from Usuario u join fetch u.tienda t
                        where u.rol = :rol
                        order by t.id, lower(u.username)""", Usuario.class)
                .setParameter("rol", RolUsuario.TIENDA)
                .getResultList();
    }
}
