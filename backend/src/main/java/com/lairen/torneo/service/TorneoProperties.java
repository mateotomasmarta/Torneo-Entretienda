package com.lairen.torneo.service;

import java.time.Duration;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del torneo (prefijo "torneo" en application.yml).
 *
 * @param juego       nombre exacto del juego en TopDeck (RES-05)
 * @param zonaHoraria zona para calcular el día de cada fecha a partir del inicio de TopDeck
 * @param sync        sincronización automática con TopDeck
 */
@ConfigurationProperties(prefix = "torneo")
public record TorneoProperties(String juego, ZoneId zonaHoraria, Sync sync) {

    /**
     * @param habilitada           si corre el sincronizador programado
     * @param intervalo            cada cuánto corre (RNF-03: como máximo cada 1-2 minutos)
     * @param anticipacionProximas cuánto antes del inicio se empieza a consultar una fecha próxima
     */
    public record Sync(boolean habilitada, Duration intervalo, Duration anticipacionProximas) {
    }
}
