package com.lairen.torneo.client;

import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente de la API v2 de TopDeck (https://topdeck.gg/docs/tournaments-v2).
 *
 * - Autenticación: la API key va cruda en el header Authorization (RES-02).
 * - Cada método pasa por el rate limiter y el retry de Resilience4j (instancia "topdeck",
 *   configurada en application.yml): el retry reintenta 429, 5xx y errores de red;
 *   un 404 o un 401 no se reintentan (RNF-04).
 * - Solo se usan endpoints de lectura pública: nada de /attendees, /register ni clock (RES-08).
 */
@Component
public class TopDeckClient {

    static final String INSTANCIA = "topdeck";

    private final RestClient http;

    public TopDeckClient(RestClient.Builder builder, TopDeckProperties props) {
        this.http = builder
                .baseUrl(props.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, props.apiKey())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultStatusHandler(HttpStatusCode::isError, TopDeckClient::traducirError)
                .build();
    }

    /** Estado, nombre, juego y fechas del torneo (límite 100/min). */
    @Retry(name = INSTANCIA)
    @RateLimiter(name = INSTANCIA)
    public TopDeckInfo obtenerInfo(String tid) {
        return http.get()
                .uri("/v2/tournaments/{tid}/info", tid)
                .retrieve()
                .body(TopDeckInfo.class);
    }

    /** Standings y rondas en una sola llamada, así salen del mismo instante (límite 50/min). */
    @Retry(name = INSTANCIA)
    @RateLimiter(name = INSTANCIA)
    public TopDeckTorneo obtenerTorneo(String tid) {
        return http.get()
                .uri("/v2/tournaments/{tid}", tid)
                .retrieve()
                .body(TopDeckTorneo.class);
    }

    private static void traducirError(HttpRequest request, ClientHttpResponse response) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            throw new TorneoNoEncontradoException("TopDeck no encontró el torneo: " + request.getURI().getPath());
        }
        if (status.value() == HttpStatus.TOO_MANY_REQUESTS.value()) {
            throw new TopDeckLimiteException(retryAfter(response));
        }
        if (status.value() == HttpStatus.UNAUTHORIZED.value() || status.value() == HttpStatus.FORBIDDEN.value()) {
            throw new TopDeckException("TopDeck rechazó la API key (" + status.value()
                    + "). Revisar la variable TOPDECK_API_KEY");
        }
        if (status.is5xxServerError()) {
            throw new TopDeckNoDisponibleException("TopDeck respondió " + status.value()
                    + " en " + request.getURI().getPath());
        }
        throw new TopDeckException("TopDeck respondió " + status.value() + " en " + request.getURI().getPath());
    }

    private static Long retryAfter(ClientHttpResponse response) {
        String valor = response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER);
        if (valor == null) {
            return null;
        }
        try {
            return Long.parseLong(valor.trim());
        } catch (NumberFormatException e) {
            return null; // Retry-After también puede venir como fecha HTTP: no lo usamos
        }
    }
}
