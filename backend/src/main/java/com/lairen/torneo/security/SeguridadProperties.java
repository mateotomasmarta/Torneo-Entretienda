package com.lairen.torneo.security;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de seguridad (prefijo "seguridad" en application.yml).
 *
 * @param jwt    firma y duración de los tokens
 * @param admins usuarios admin que se crean al arrancar, desde variables de entorno (RNF-05)
 */
@ConfigurationProperties(prefix = "seguridad")
public record SeguridadProperties(Jwt jwt, List<Admin> admins) {

    public SeguridadProperties {
        admins = admins == null ? List.of() : admins;
    }

    /**
     * @param secreto  clave HS256 (JWT_SECRET), mínimo 32 caracteres
     * @param duracion cuánto dura un token
     */
    public record Jwt(String secreto, Duration duracion) {
    }

    public record Admin(String usuario, String clave) {

        public boolean completo() {
            return usuario != null && !usuario.isBlank() && clave != null && !clave.isBlank();
        }
    }
}
