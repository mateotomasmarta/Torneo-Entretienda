package com.lairen.torneo.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckRonda;
import com.lairen.torneo.client.dto.TopDeckRonda.Mesa;
import com.lairen.torneo.client.dto.TopDeckStanding;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Prueba el cliente sin red: MockRestServiceServer simula las respuestas de TopDeck.
 * Los JSON de src/test/resources/topdeck siguen el formato de la documentación oficial.
 * (El retry y el rate limiter no se activan acá: son aspectos de Spring.)
 */
class TopDeckClientTest {

    static final String BASE = "https://topdeck.test/api";

    MockRestServiceServer servidor;
    TopDeckClient cliente;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        cliente = new TopDeckClient(builder, new TopDeckProperties(BASE, "clave-de-prueba"));
    }

    @Test
    void obtenerInfoMandaLaApiKeyCrudaYLeeElEstado() {
        servidor.expect(requestTo(BASE + "/v2/tournaments/lairen-dealers-1/info"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "clave-de-prueba"))
                .andRespond(withSuccess(new ClassPathResource("topdeck/info.json"), MediaType.APPLICATION_JSON));

        TopDeckInfo info = cliente.obtenerInfo("lairen-dealers-1");

        assertThat(info.tid()).isEqualTo("lairen-dealers-1");
        assertThat(info.game()).isEqualTo("Lairen: La Historia");
        assertThat(info.status()).isEqualTo(TopDeckInfo.TERMINADO);
        assertThat(info.startDate()).isEqualTo(1764295200L);
        servidor.verify();
    }

    @Test
    void obtenerTorneoLeeStandingsYRondas() {
        servidor.expect(requestTo(BASE + "/v2/tournaments/lairen-dealers-1"))
                .andRespond(withSuccess(new ClassPathResource("topdeck/torneo.json"), MediaType.APPLICATION_JSON));

        TopDeckTorneo torneo = cliente.obtenerTorneo("lairen-dealers-1");

        assertThat(torneo.standings())
                .extracting(TopDeckStanding::standing, TopDeckStanding::id, TopDeckStanding::points,
                        TopDeckStanding::opponentWinRate)
                .containsExactly(
                        tuple(1, "td-mateo", 9, new BigDecimal("0.4444")),
                        tuple(2, "td-carlos", 6, new BigDecimal("0.5556")),
                        tuple(3, "td-lucia", 1, new BigDecimal("0.6667")));

        // la ronda llega como número en las suizas y como texto en los playoffs
        assertThat(torneo.rounds()).extracting(TopDeckRonda::round).containsExactly("1", "2", "Finals");
    }

    @Test
    void distingueGanadorByeEmpateYPartidoSinTerminar() {
        servidor.expect(requestTo(BASE + "/v2/tournaments/lairen-dealers-1"))
                .andRespond(withSuccess(new ClassPathResource("topdeck/torneo.json"), MediaType.APPLICATION_JSON));

        TopDeckTorneo torneo = cliente.obtenerTorneo("lairen-dealers-1");
        Mesa ganada = torneo.rounds().get(0).tables().get(0);
        Mesa bye = torneo.rounds().get(0).tables().get(1);
        Mesa empate = torneo.rounds().get(1).tables().get(0);
        Mesa enJuego = torneo.rounds().get(2).tables().get(0);

        assertThat(ganada.winnerId()).isEqualTo("td-mateo");
        assertThat(ganada.terminada()).isTrue();
        assertThat(bye.esBye()).isTrue();
        assertThat(bye.table()).isEqualTo("Byes");
        assertThat(bye.players()).hasSize(1);
        assertThat(empate.esEmpate()).isTrue();
        assertThat(enJuego.winnerId()).isNull();
        assertThat(enJuego.terminada()).isFalse();
    }

    @Test
    void un404EsTorneoNoEncontrado() {
        servidor.expect(requestTo(BASE + "/v2/tournaments/no-existe/info"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": \"Tournament not found\"}"));

        assertThatThrownBy(() -> cliente.obtenerInfo("no-existe"))
                .isInstanceOf(TorneoNoEncontradoException.class)
                .hasMessageContaining("no-existe");
    }

    @Test
    void un429EsLimiteYLeeElRetryAfter() {
        servidor.expect(requestTo(BASE + "/v2/tournaments/lairen-dealers-1"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .header(HttpHeaders.RETRY_AFTER, "42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": \"Rate limit exceeded\", \"retryAfterSeconds\": 42}"));

        assertThatThrownBy(() -> cliente.obtenerTorneo("lairen-dealers-1"))
                .isInstanceOfSatisfying(TopDeckLimiteException.class,
                        e -> assertThat(e.getRetryAfterSegundos()).isEqualTo(42L));
    }

    @Test
    void un5xxEsNoDisponible() {
        servidor.expect(requestTo(BASE + "/v2/tournaments/lairen-dealers-1"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> cliente.obtenerTorneo("lairen-dealers-1"))
                .isInstanceOf(TopDeckNoDisponibleException.class);
    }

    @Test
    void un401EsErrorDeApiKeyYNoSeReintenta() {
        servidor.expect(requestTo(BASE + "/v2/tournaments/lairen-dealers-1/info"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": \"Invalid API key\"}"));

        assertThatThrownBy(() -> cliente.obtenerInfo("lairen-dealers-1"))
                .isExactlyInstanceOf(TopDeckException.class)
                .hasMessageContaining("TOPDECK_API_KEY");
    }
}
