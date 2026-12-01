package com.lairen.torneo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lairen.torneo.client.TopDeckClient;
import com.lairen.torneo.client.dto.TopDeckStanding;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import com.lairen.torneo.dto.publico.InscriptosResponse;
import com.lairen.torneo.dto.publico.InscriptosResponse.Inscripto;
import com.lairen.torneo.dto.publico.JugadorRef;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.Jugador;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.repository.JugadorRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

/** Inscriptos a una fecha próxima, sin base ni TopDeck reales. */
class InscripcionServiceTest {

    static final Instant AHORA = Instant.parse("2026-12-01T20:00:00Z");

    FechaRepository fechas = mock(FechaRepository.class);
    JugadorRepository jugadores = mock(JugadorRepository.class);
    TopDeckClient topdeck = mock(TopDeckClient.class);
    Instant ahora = AHORA;
    InscripcionService servicio;

    static Fecha fecha(long id, String tid, EstadoFecha estado) {
        Fecha f = new Fecha(tid, null, null, estado, null);
        ReflectionTestUtils.setField(f, "id", id);
        return f;
    }

    static Jugador jugador(long id, String topdeckId, String nombre, Jugador unidoA) {
        Jugador j = new Jugador(topdeckId, nombre);
        ReflectionTestUtils.setField(j, "id", id);
        j.setUnidoA(unidoA);
        return j;
    }

    static TopDeckStanding inscripto(int posicion, String id, String nombre) {
        return new TopDeckStanding(posicion, nombre, id, 0, null, null);
    }

    @BeforeEach
    void setUp() {
        Clock reloj = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zona) { return this; }
            @Override public Instant instant() { return ahora; }
        };
        servicio = new InscripcionService(fechas, jugadores, topdeck, TransactionOperations.withoutTransaction(), reloj);

        when(fechas.buscarPorId(1L)).thenReturn(Optional.of(fecha(1, "proxima", EstadoFecha.PROXIMA)));
        when(fechas.buscarPorId(2L)).thenReturn(Optional.of(fecha(2, "terminada", EstadoFecha.TERMINADA)));
        Jugador mateo = jugador(10, "td-mateo", "Mateo", null);
        when(jugadores.listarTodos()).thenReturn(List.of(mateo, jugador(11, "td-mateo-2", "Mateo 2da", mateo)));
        when(topdeck.obtenerTorneo("proxima")).thenReturn(new TopDeckTorneo(null, List.of(
                inscripto(1, "td-nuevo", "  Zoe Nueva "),
                inscripto(2, "td-mateo-2", "Mateo 2da"),
                inscripto(3, "td-otro", "Ángel Otro")), List.of()));
    }

    @Test
    void listaLosInscriptosPorNombreYReconoceALosQueYaJugaron() {
        InscriptosResponse r = servicio.inscriptos(1);

        assertThat(r.cantidad()).isEqualTo(3);
        assertThat(r.actualizado()).isEqualTo(AHORA);
        // el acento no cambia el orden; el nombre llega sin espacios de más
        assertThat(r.inscriptos()).extracting(Inscripto::nombre).containsExactly("Ángel Otro", "Mateo 2da", "Zoe Nueva");
        // la cuenta unida se muestra como su principal; los nuevos no tienen jugador todavía
        assertThat(r.inscriptos().get(1).jugador()).isEqualTo(new JugadorRef(10, "Mateo"));
        assertThat(r.inscriptos().get(0).jugador()).isNull();
    }

    @Test
    void guardaLaRespuestaDeTopDeckUnMinuto() {
        servicio.inscriptos(1);
        ahora = AHORA.plusSeconds(59);
        assertThat(servicio.inscriptos(1).actualizado()).isEqualTo(AHORA);
        verify(topdeck, times(1)).obtenerTorneo("proxima");

        ahora = AHORA.plusSeconds(61);
        assertThat(servicio.inscriptos(1).actualizado()).isEqualTo(ahora);
        verify(topdeck, times(2)).obtenerTorneo("proxima");
    }

    @Test
    void soloLasFechasProximasTienenInscripcion() {
        assertThatThrownBy(() -> servicio.inscriptos(2))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessageContaining("próximas");
    }

    @Test
    void unaFechaQueNoExisteEs404() {
        when(fechas.buscarPorId(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.inscriptos(99)).isInstanceOf(NoEncontradoException.class);
    }
}
