package com.lairen.torneo.service;

import com.lairen.torneo.dto.UsuarioResponse;
import com.lairen.torneo.entity.Tienda;
import com.lairen.torneo.entity.Usuario;
import com.lairen.torneo.repository.TiendaRepository;
import com.lairen.torneo.repository.UsuarioRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Usuarios de tienda, que maneja un admin. Los admins no se tocan desde acá: salen de las variables
 * de entorno (InicializadorAdmins).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final TiendaRepository tiendas;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.listarDeTiendas().stream().map(UsuarioResponse::de).toList();
    }

    public UsuarioResponse crear(String username, String password, long tiendaId) {
        if (usuarios.buscarPorUsername(username).isPresent()) {
            throw new DatoInvalidoException("Ya existe un usuario " + username);
        }
        Tienda tienda = tiendas.buscarPorId(tiendaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la tienda " + tiendaId));
        Usuario usuario = usuarios.guardar(Usuario.deTienda(username, encoder.encode(password), tienda));
        return UsuarioResponse.de(usuario);
    }

    public UsuarioResponse cambiarClave(long id, String password) {
        Usuario usuario = deTienda(id);
        usuario.setPasswordHash(encoder.encode(password));
        usuario.invalidarTokens();   // las sesiones abiertas con la clave vieja se cortan
        return UsuarioResponse.de(usuario);
    }

    /** Las fechas que cargó quedan, sin "cargada por". */
    public void borrar(long id) {
        usuarios.borrar(deTienda(id));
    }

    private Usuario deTienda(long id) {
        Usuario usuario = usuarios.buscarConTienda(id)
                .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + id));
        if (usuario.esAdmin()) {
            throw new DatoInvalidoException("Los admins se manejan con las variables de entorno, no desde el panel");
        }
        return usuario;
    }
}
