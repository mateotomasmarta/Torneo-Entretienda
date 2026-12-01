package com.lairen.torneo.security;

import com.lairen.torneo.entity.RolUsuario;
import com.lairen.torneo.entity.Usuario;
import com.lairen.torneo.repository.UsuarioRepository;
import com.lairen.torneo.security.SeguridadProperties.Admin;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea los admins al arrancar con las credenciales de las variables de entorno (RNF-05).
 * Las variables mandan: si el admin ya existe y la contraseña cambió, se actualiza.
 * Si a un admin le faltan variables, se saltea con un aviso.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InicializadorAdmins implements ApplicationRunner {

    private final SeguridadProperties props;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int configurados = 0;
        for (int i = 0; i < props.admins().size(); i++) {
            Admin admin = props.admins().get(i);
            if (!admin.completo()) {
                log.warn("Admin {}: faltan ADMIN{}_USER o ADMIN{}_PASS, se saltea", i + 1, i + 1, i + 1);
                continue;
            }
            sincronizar(admin);
            configurados++;
        }
        if (configurados == 0) {
            log.warn("No hay ningún admin configurado: nadie va a poder entrar al panel");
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
            log.warn("Admin {}: era un usuario de tienda y pasa a ser admin", admin.usuario());
        }
        if (!encoder.matches(admin.clave(), usuario.getPasswordHash())) {
            usuario.setPasswordHash(encoder.encode(admin.clave()));
            log.info("Admin {}: contraseña actualizada", admin.usuario());
        }
    }
}
