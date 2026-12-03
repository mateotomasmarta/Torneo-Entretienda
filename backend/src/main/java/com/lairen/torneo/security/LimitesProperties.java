package com.lairen.torneo.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Límites contra la fuerza bruta y el abuso (prefijo "seguridad.limites" en application.yml).
 *
 * @param loginPorIp       intentos de login desde una misma IP
 * @param fallosPorUsuario logins fallidos contra un mismo usuario (desde cualquier IP)
 * @param loginGlobal      fusible: intentos de login en total, entre todos
 * @param apiPorIp         pedidos a /api/** desde una misma IP
 */
@ConfigurationProperties(prefix = "seguridad.limites")
public record LimitesProperties(Limite loginPorIp, Limite fallosPorUsuario, Limite loginGlobal, Limite apiPorIp) {

    /** A lo sumo {@code cantidad} cada {@code ventana}. */
    public record Limite(int cantidad, Duration ventana) {

        public LimitadorPorClave limitador() {
            return new LimitadorPorClave(cantidad, ventana);
        }
    }
}
