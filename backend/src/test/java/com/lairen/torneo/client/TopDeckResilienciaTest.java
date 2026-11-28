package com.lairen.torneo.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.lairen.torneo.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Verifica con el contexto de Spring que el retry de Resilience4j esté activo:
 * reintenta los errores transitorios y no reintenta un 404.
 */
@SpringBootTest(properties = {
        "topdeck.base-url=https://topdeck.test/api",
        "resilience4j.retry.instances.topdeck.wait-duration=10ms" // sin esperas reales en el test
})
@Import({TestcontainersConfiguration.class, TopDeckResilienciaTest.ClienteSimulado.class})
class TopDeckResilienciaTest {

    static final String URL_INFO = "https://topdeck.test/api/v2/tournaments/lairen-dealers-1/info";

    @TestConfiguration
    static class ClienteSimulado {

        static final RestClient.Builder BUILDER = RestClient.builder();
        static final MockRestServiceServer SERVIDOR = MockRestServiceServer.bindTo(BUILDER).build();

        /** Reemplaza el RestClient.Builder autoconfigurado por uno conectado al servidor simulado. */
        @Bean
        @Primary
        RestClient.Builder restClientBuilderSimulado() {
            return BUILDER;
        }
    }

    @Autowired TopDeckClient cliente;

    MockRestServiceServer servidor = ClienteSimulado.SERVIDOR;

    @BeforeEach
    void setUp() {
        servidor.reset();
    }

    @Test
    void reintentaLosErroresTransitoriosHastaQueTopDeckResponde() {
        servidor.expect(times(2), requestTo(URL_INFO)).andRespond(withServerError());
        servidor.expect(once(), requestTo(URL_INFO))
                .andRespond(withSuccess(new ClassPathResource("topdeck/info.json"), MediaType.APPLICATION_JSON));

        assertThat(cliente.obtenerInfo("lairen-dealers-1").status()).isEqualTo("Complete");
        servidor.verify();
    }

    @Test
    void seRindeDespuesDeCuatroIntentos() {
        servidor.expect(times(4), requestTo(URL_INFO)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> cliente.obtenerInfo("lairen-dealers-1"))
                .isInstanceOf(TopDeckLimiteException.class);
        servidor.verify();
    }

    @Test
    void unTorneoInexistenteNoSeReintenta() {
        servidor.expect(once(), requestTo(URL_INFO)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> cliente.obtenerInfo("lairen-dealers-1"))
                .isInstanceOf(TorneoNoEncontradoException.class);
        servidor.verify();
    }
}
