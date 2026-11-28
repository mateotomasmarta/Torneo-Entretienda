package com.lairen.torneo.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de la API de TopDeck (prefijo "topdeck" en application.yml).
 *
 * @param baseUrl URL base de la API, por ejemplo https://topdeck.gg/api (RES-02)
 * @param apiKey  API key de TopDeck. Llega por la variable TOPDECK_API_KEY y nunca
 *                se expone al front ni se sube al repositorio (RNF-01)
 */
@ConfigurationProperties(prefix = "topdeck")
public record TopDeckProperties(String baseUrl, String apiKey) {
}
