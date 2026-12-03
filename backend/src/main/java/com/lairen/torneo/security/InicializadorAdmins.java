package com.lairen.torneo.security;

import com.lairen.torneo.entity.RolUsuario;
import com.lairen.torneo.entity.Usuario;
import com.lairen.torneo.repository.UsuarioRepository;
import com.lairen.torneo.security.SeguridadProperties.Admin;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea los admins al arrancar con las credenciales de las variables de entorno (RNF-05).
 * Las variables mandan: si el admin ya existe y la contraseña cambió, se actualiza, y los admins
 * que ya no figuran en las variables se borran (las fechas que cargaron quedan).
 * Si a un admin le faltan variables, se saltea con un aviso.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InicializadorAdmins implements ApplicationRunner {

    /** Largo mínimo recomendado para las contraseñas de admin (las de tienda exigen 8). */
    static final int CLAVE_RECOMENDADA = 12;

    private final SeguridadProperties props;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Set<String> configurados = new HashSet<>();
        for (int i = 0; i < props.admins().size(); i++) {
            Admin admin = props.admins().get(i);
            if (!admin.completo()) {
                log.warn("Admin {}: faltan ADMIN{}_USER o ADMIN{}_PASS, se saltea", i + 1, i + 1, i + 1);
                continue;
            }
            if (admin.clave().length() < CLAVE_RECOMENDADA) {
                // no se bloquea (dejaría el panel sin ese admin), pero queda a la vista en el log del deploy
                log.warn("Admin {}: ADMIN{}_PASS tiene menos de {} caracteres; conviene una más larga",
                        admin.usuario(), i + 1, CLAVE_RECOMENDADA);
            }
            sincronizar(admin);
            configurados.add(admin.usuario());
        }
        if (configurados.isEmpty()) {
            // sin ninguno configurado no se borra nada: mejor no dejar el panel sin admins por un error de configuración
            log.warn("No hay ningún admin configurado: nadie va a poder entrar al panel");
            return;
        }
        borrarLosQueYaNoEstan(configurados);
    }

    /** Si se cambió el nombre de un admin en las variables, el viejo deja de existir (y de poder entrar). */
    private void borrarLosQueYaNoEstan(Set<String> configurados) {
        for (Usuario viejo : usuarios.listarAdmins()) {
            if (!configurados.contains(viejo.getUsername())) {
                usuarios.borrar(viejo);
                log.info("Admin {} borrado: ya no está en las variables de entorno", viejo.getUsername());
            }
        }
    }

    private void sincronizar(Admin admin) {
        Optional<Usuario> existente = usuarios.buscarPorUsername(admin.usuario());
        if (existente.isEmpty()) {
            usuarios.guardar(new Usuario(admin.usuario(), encoder.encode(admin.clave())));
            log.info("Admin {} creado", admin.usuario());
            return;
        }
        Usuario usuario = existente.get();
        if (!usuario.esAdmin()) {
            // las variables mandan: si alguien creó un usuario de tienda con ese nombre, pasa a ser el admin
            usuario.setRol(RolUsuario.ADMIN);
            usuario.setTienda(null);
            usuario.invalidarTokens();   // sus tokens de tienda dejan de valer
            log.warn("Admin {}: era un usuario de tienda y pasa a ser admin", admin.usuario());
        }
        if (!encoder.matches(admin.clave(), usuario.getPasswordHash())) {
            usuario.setPasswordHash(encoder.encode(admin.clave()));
            usuario.invalidarTokens();   // las sesiones abiertas con la clave vieja se cortan
            log.info("Admin {}: contraseña actualizada", admin.usuario());
        }
    }
}
