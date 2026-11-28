package com.lairen.torneo.service.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lairen.torneo.client.TopDeckException;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.service.DatoInvalidoException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TidYRondasTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "mini-liga-2-fecha-4",
            "  mini-liga-2-fecha-4  ",
            "https://topdeck.gg/event/mini-liga-2-fecha-4",
            "https://topdeck.gg/event/mini-liga-2-fecha-4/",
            "https://topdeck.gg/event/mini-liga-2-fecha-4?tab=standings",
            "http://www.topdeck.gg/event/mini-liga-2-fecha-4#ronda-3",
            "topdeck.gg/event/mini-liga-2-fecha-4",
            "https://topdeck.gg/bracket/mini-liga-2-fecha-4"
    })
    void extraeElTidDelLinkODelTidSolo(String entrada) {
        assertThat(Tid.extraer(entrada)).isEqualTo("mini-liga-2-fecha-4");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "https://otrositio.com/event/x", "https://topdeck.gg/", "no es un tid!"})
    void rechazaLoQueNoEsUnTorneo(String entrada) {
        assertThatThrownBy(() -> Tid.extraer(entrada)).isInstanceOf(DatoInvalidoException.class);
    }

    @Test
    void traduceElEstadoDeTopDeck() {
        assertThat(EstadoTopDeck.aEstadoFecha("Not Started")).isEqualTo(EstadoFecha.PROXIMA);
        assertThat(EstadoTopDeck.aEstadoFecha("Ongoing")).isEqualTo(EstadoFecha.EN_CURSO);
        assertThat(EstadoTopDeck.aEstadoFecha("Complete")).isEqualTo(EstadoFecha.TERMINADA);
        assertThatThrownBy(() -> EstadoTopDeck.aEstadoFecha("Cancelled")).isInstanceOf(TopDeckException.class);
    }

    @Test
    void losPlayoffsVanDespuesDeLaUltimaSuiza() {
        assertThat(OrdenRondas.calcular(List.of("1", "2", "3", "Top 4", "Finals")))
                .containsExactly(1, 2, 3, 4, 5);
        assertThat(OrdenRondas.calcular(List.of("1", "2"))).containsExactly(1, 2);
        assertThat(OrdenRondas.calcular(List.of("Top 8", "Finals"))).containsExactly(1, 2);
        assertThat(OrdenRondas.calcular(List.of())).isEmpty();
    }
}
