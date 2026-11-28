package com.lairen.torneo.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.lairen.torneo.TestcontainersConfiguration;
import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckRonda;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Prueba contra la API REAL de TopDeck, con un torneo de Lairen ya terminado.
 * No corre en el build normal. Para correrla (con TOPDECK_API_KEY en backend/.env):
 *
 *   ./mvnw test -Dtest=TopDeckRealTest -Dtopdeck.real=true
 *
 * Opcional: -Dtopdeck.tid=otro-torneo
 */
@EnabledIfSystemProperty(named = "topdeck.real", matches = "true")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class TopDeckRealTest {

    static final String TID = System.getProperty("topdeck.tid", "mini-liga-2-fecha-4");

    @Autowired TopDeckClient cliente;

    @Test
    void leeInfoDeUnTorneoRealDeLairen() {
        TopDeckInfo info = cliente.obtenerInfo(TID);

        System.out.println("INFO: " + info);
        assertThat(info.tid()).isEqualTo(TID);
        assertThat(info.game()).isEqualTo("Lairen: La Historia");
        assertThat(info.status()).isIn(TopDeckInfo.NO_EMPEZADO, TopDeckInfo.EN_CURSO, TopDeckInfo.TERMINADO);
        assertThat(info.startDate()).isNotNull();
    }

    @Test
    void leeStandingsYRondasDeUnTorneoReal() {
        TopDeckTorneo torneo = cliente.obtenerTorneo(TID);

        torneo.standings().forEach(s -> System.out.println("STANDING: " + s));
        torneo.rounds().forEach(r -> System.out.println(
                "RONDA " + r.round() + ": " + r.tables().size() + " mesas"));

        assertThat(torneo.standings()).isNotEmpty().allSatisfy(s -> {
            assertThat(s.id()).isNotBlank();
            assertThat(s.standing()).isPositive();
            assertThat(s.points()).isNotNull();
            assertThat(s.opponentWinRate()).isBetween(java.math.BigDecimal.ZERO, java.math.BigDecimal.ONE);
        });
        assertThat(torneo.rounds()).isNotEmpty();
        assertThat(torneo.rounds()).flatExtracting(TopDeckRonda::tables).allSatisfy(m -> {
            assertThat(m.players()).isNotEmpty();
            if (m.terminada() && !m.esEmpate()) {
                assertThat(m.players()).extracting(TopDeckRonda.JugadorMesa::id).contains(m.winnerId());
            }
        });
    }
}
