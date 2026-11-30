package com.lairen.torneo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lairen.torneo.TestcontainersConfiguration;
import com.lairen.torneo.client.TopDeckClient;
import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckRonda;
import com.lairen.torneo.client.dto.TopDeckRonda.JugadorMesa;
import com.lairen.torneo.client.dto.TopDeckRonda.Mesa;
import com.lairen.torneo.client.dto.TopDeckStanding;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.Partido;
import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.entity.ResultadoFecha;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.repository.JugadorRepository;
import com.lairen.torneo.repository.PartidoRepository;
import com.lairen.torneo.repository.ResultadoFechaRepository;
import com.lairen.torneo.repository.SemanaRepository;
import com.lairen.torneo.repository.TiendaRepository;
import com.lairen.torneo.repository.UsuarioRepository;
import com.lairen.torneo.service.sync.SincronizacionPersistencia;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Alta y sincronización de fechas contra Postgres real, con TopDeck simulado (Mockito).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TestcontainersConfiguration.class, FechaServiceTest.Config.class,
        FechaService.class, SincronizacionPersistencia.class,
        TiendaRepository.class, SemanaRepository.class, FechaRepository.class, JugadorRepository.class,
        ResultadoFechaRepository.class, PartidoRepository.class, UsuarioRepository.class
})
class FechaServiceTest {

    @TestConfiguration
    @EnableConfigurationProperties(TorneoProperties.class)
    static class Config {
    }

    static final String TID = "lairen-dealers-1";
    static final String LAIREN = "Lairen: La Historia";
    /** 2025-11-28 02:00 UTC = 27/11 a las 23:00 en Buenos Aires. */
    static final long INICIO = 1764295200L;

    @MockitoBean TopDeckClient topdeck;

    @Autowired FechaService servicio;
    @Autowired TestEntityManager em;
    @Autowired TiendaRepository tiendas;
    @Autowired FechaRepository fechas;
    @Autowired SemanaRepository semanas;
    @Autowired JugadorRepository jugadores;
    @Autowired ResultadoFechaRepository resultados;
    @Autowired PartidoRepository partidos;

    long dealers;
    long antigua;

    @BeforeEach
    void setUp() {
        dealers = tiendas.buscarPorRegla(ReglaEnum.DEALERS).orElseThrow().getId();
        antigua = tiendas.buscarPorRegla(ReglaEnum.ANTIGUA).orElseThrow().getId();
    }

    static TopDeckInfo info(String status) {
        return new TopDeckInfo(TID, "Lairen Semana 1", LAIREN, "", INICIO, null, status);
    }

    static TopDeckStanding standing(int posicion, String id, String nombre, int puntos) {
        return new TopDeckStanding(posicion, nombre, id, puntos, null, new BigDecimal("0.4444444444444444"));
    }

    static Mesa mesa(String ganador, String status, String... ids) {
        return new Mesa("1", java.util.Arrays.stream(ids).map(id -> new JugadorMesa(id, id)).toList(),
                null, ganador, status);
    }

    /** Torneo terminado: 3 rondas, con bye, empate y final. */
    static TopDeckTorneo torneoTerminado() {
        return new TopDeckTorneo(null,
                List.of(standing(1, "td-mateo", "Mateo", 9),
                        standing(2, "td-carlos", "Carlos", 4),
                        standing(3, "td-lucia", "Lucía", 4)),
                List.of(new TopDeckRonda("1", List.of(
                                mesa("td-mateo", "Completed", "td-mateo", "td-carlos"),
                                new Mesa("Byes", List.of(new JugadorMesa("Lucía", "td-lucia")), null, null, "Bye"))),
                        new TopDeckRonda("2", List.of(mesa("Draw", "Completed", "td-carlos", "td-lucia"))),
                        new TopDeckRonda("Finals", List.of(mesa("td-mateo", "Completed", "td-mateo", "td-lucia")))));
    }

    @Test
    void altaDeUnTorneoTerminadoLoSincronizaYQuedaDefinitivo() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Complete"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(torneoTerminado());

        long id = servicio.alta("https://topdeck.gg/event/" + TID, dealers, 1, null);
        em.flush();
        em.clear();

        Fecha fecha = fechas.buscarPorId(id).orElseThrow();
        assertThat(fecha.getEstado()).isEqualTo(EstadoFecha.TERMINADA);
        assertThat(fecha.isDefinitiva()).isTrue();
        assertThat(fecha.getInicio()).isEqualTo(Instant.ofEpochSecond(INICIO));
        assertThat(fecha.getDia()).isEqualTo(LocalDate.of(2025, 11, 27)); // hora de Buenos Aires
        assertThat(fecha.getUltimaSincronizacion()).isNotNull();
        assertThat(semanas.buscarPorNumero(1)).isPresent(); // la semana se creó sola

        assertThat(resultados.listarPorFecha(id))
                .extracting(r -> r.getJugador().getTopdeckId(), ResultadoFecha::getPosicion, ResultadoFecha::getPuntos,
                        ResultadoFecha::isProvisorio)
                .containsExactly(
                        tuple("td-mateo", 1, 9, false),
                        tuple("td-carlos", 2, 4, false),
                        tuple("td-lucia", 3, 4, false));
        assertThat(resultados.listarPorFecha(id).getFirst().getDatoOponente())
                .isEqualByComparingTo("0.4444444444");

        assertThat(partidos.listarPorFecha(id))
                .extracting(Partido::getRonda, Partido::getEtiquetaRonda,
                        p -> p.getJugadorB() == null ? null : p.getJugadorB().getTopdeckId(),
                        p -> p.getGanador() == null ? null : p.getGanador().getTopdeckId())
                .containsExactlyInAnyOrder(
                        tuple(1, "1", "td-carlos", "td-mateo"),
                        tuple(1, "1", null, "td-lucia"),       // bye: victoria de Lucía
                        tuple(2, "2", "td-lucia", null),       // empate
                        tuple(3, "Finals", "td-lucia", "td-mateo"));
        assertThat(jugadores.contar()).isEqualTo(3);
    }

    @Test
    void altaDeUnTorneoQueNoEmpezoNoTraeStandings() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Not Started"));

        long id = servicio.alta(TID, dealers, 1, null);

        Fecha fecha = fechas.buscarPorId(id).orElseThrow();
        assertThat(fecha.getEstado()).isEqualTo(EstadoFecha.PROXIMA);
        assertThat(fecha.isDefinitiva()).isFalse();
        assertThat(fecha.getInicio()).isEqualTo(Instant.ofEpochSecond(INICIO));
        assertThat(resultados.contar()).isZero();
        verify(topdeck, never()).obtenerTorneo(anyString());
    }

    @Test
    void altaRechazaUnTorneoYaCargadoSinConsultarTopDeck() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Not Started"));
        servicio.alta(TID, dealers, 1, null);

        assertThatThrownBy(() -> servicio.alta(TID, antigua, 1, null))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessageContaining("ya está cargado");
        verify(topdeck, org.mockito.Mockito.times(1)).obtenerInfo(TID);
    }

    @Test
    void altaRechazaUnTorneoDeOtroJuego() {
        when(topdeck.obtenerInfo(TID))
                .thenReturn(new TopDeckInfo(TID, "Commander night", "Magic: The Gathering", "EDH", INICIO, null, "Complete"));

        assertThatThrownBy(() -> servicio.alta(TID, dealers, 1, null))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessageContaining("Magic: The Gathering");
        assertThat(fechas.contar()).isZero();
    }

    @Test
    void altaRechazaUnaSegundaFechaDeLaMismaTiendaEnLaSemana() {
        when(topdeck.obtenerInfo(anyString())).thenReturn(info("Not Started"));
        servicio.alta("torneo-a", dealers, 1, null);

        assertThatThrownBy(() -> servicio.alta("torneo-b", dealers, 1, null))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessageContaining("ya tiene una fecha de Magic Dealers");
    }

    @Test
    void cadaSincronizacionReemplazaLosResultadosYAlTerminarQuedanDefinitivos() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Ongoing"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(new TopDeckTorneo(null,
                List.of(standing(1, "td-mateo", "Mateo", 3), standing(2, "td-carlos", "Carlos", 0)),
                List.of(new TopDeckRonda("1", List.of(mesa(null, "Active", "td-mateo", "td-carlos"))))));
        long id = servicio.alta(TID, dealers, 1, null);

        Fecha enCurso = fechas.buscarPorId(id).orElseThrow();
        assertThat(enCurso.getEstado()).isEqualTo(EstadoFecha.EN_CURSO);
        assertThat(enCurso.isDefinitiva()).isFalse();
        assertThat(resultados.listarPorFecha(id)).hasSize(2).allMatch(ResultadoFecha::isProvisorio);

        when(topdeck.obtenerInfo(TID)).thenReturn(info("Complete"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(torneoTerminado());
        servicio.sincronizar(id);
        em.flush();
        em.clear();

        Fecha terminada = fechas.buscarPorId(id).orElseThrow();
        assertThat(terminada.getEstado()).isEqualTo(EstadoFecha.TERMINADA);
        assertThat(terminada.isDefinitiva()).isTrue();
        assertThat(resultados.listarPorFecha(id)).hasSize(3).noneMatch(ResultadoFecha::isProvisorio);
        assertThat(partidos.listarPorFecha(id)).hasSize(4);
    }

    @Test
    void elNombreDelJugadorSeActualizaConElUltimoDeTopDeck() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Complete"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(torneoTerminado());
        long id = servicio.alta(TID, dealers, 1, null);

        when(topdeck.obtenerTorneo(TID)).thenReturn(new TopDeckTorneo(null,
                List.of(standing(1, "td-mateo", "Mateo Silva", 9)), List.of()));
        servicio.sincronizar(id);
        em.flush();
        em.clear();

        assertThat(jugadores.buscarPorTopdeckId("td-mateo").orElseThrow().getNombre()).isEqualTo("Mateo Silva");
    }

    @Test
    void marcarNoJugadaCreaLaFechaSinTidYNoSePuedeSincronizar() {
        long id = servicio.marcarNoJugada(antigua, 2, null);

        Fecha fecha = fechas.buscarPorId(id).orElseThrow();
        assertThat(fecha.getEstado()).isEqualTo(EstadoFecha.NO_JUGADA);
        assertThat(fecha.getTid()).isNull();
        assertThat(fecha.isDefinitiva()).isTrue();
        assertThatThrownBy(() -> servicio.sincronizar(id)).isInstanceOf(DatoInvalidoException.class);
        assertThatThrownBy(() -> servicio.marcarNoJugada(antigua, 2, null))
                .isInstanceOf(DatoInvalidoException.class);
    }

    @Test
    void borrarUnaFechaBorraSusResultados() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Complete"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(torneoTerminado());
        long id = servicio.alta(TID, dealers, 1, null);
        em.flush();
        em.clear();

        servicio.borrar(id);
        em.flush();

        assertThat(fechas.contar()).isZero();
        assertThat(resultados.contar()).isZero();
        assertThat(partidos.contar()).isZero();
        assertThat(jugadores.contar()).isZero(); // solo jugaban esa fecha: no quedan en el buscador
        assertThatThrownBy(() -> servicio.borrar(id)).isInstanceOf(NoEncontradoException.class);
    }

    @Test
    void alBorrarUnaFechaQuedanLosJugadoresQueJugaronOtras() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Complete"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(torneoTerminado()); // Mateo, Carlos y Lucía
        long dealers1 = servicio.alta(TID, dealers, 1, null);
        when(topdeck.obtenerInfo("lairen-antigua-1"))
                .thenReturn(new TopDeckInfo("lairen-antigua-1", "Antigua", LAIREN, "", INICIO, null, "Complete"));
        when(topdeck.obtenerTorneo("lairen-antigua-1")).thenReturn(new TopDeckTorneo(null,
                List.of(standing(1, "td-mateo", "Mateo", 3)), List.of()));
        servicio.alta("lairen-antigua-1", antigua, 1, null);
        em.flush();
        em.clear();

        servicio.borrar(dealers1);
        em.flush();

        assertThat(jugadores.listarTodos()).extracting(j -> j.getTopdeckId()).containsExactly("td-mateo");
    }

    @Test
    void alBorrarUnaFechaNoSePierdenLasUnionesDeJugadores() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Complete"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(torneoTerminado());
        long id = servicio.alta(TID, dealers, 1, null);
        // Lucía tiene una segunda cuenta, unida a ella, sin resultados propios
        var lucia = jugadores.buscarPorTopdeckId("td-lucia").orElseThrow();
        var segunda = jugadores.guardar(new com.lairen.torneo.entity.Jugador("td-lucia-2", "Lucía (2)"));
        segunda.setUnidoA(lucia);
        em.flush();
        em.clear();

        servicio.borrar(id);
        em.flush();
        em.clear();

        // Mateo y Carlos se borran; Lucía y su cuenta unida quedan, para no perder la unión
        assertThat(jugadores.listarTodos()).extracting(j -> j.getTopdeckId())
                .containsExactlyInAnyOrder("td-lucia", "td-lucia-2");
        assertThat(jugadores.buscarPorTopdeckId("td-lucia-2").orElseThrow().getUnidoA().getTopdeckId())
                .isEqualTo("td-lucia");
    }
}
