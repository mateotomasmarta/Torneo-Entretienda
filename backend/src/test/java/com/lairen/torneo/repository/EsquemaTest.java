package com.lairen.torneo.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lairen.torneo.TestcontainersConfiguration;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.Jugador;
import com.lairen.torneo.entity.Partido;
import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.entity.ResultadoFecha;
import com.lairen.torneo.entity.Semana;
import com.lairen.torneo.entity.Tienda;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Verifica la migración V1 contra un Postgres real (Testcontainers):
 * datos iniciales, restricciones y borrado en cascada.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class EsquemaTest {

    @Autowired TestEntityManager em;
    @Autowired TiendaRepository tiendas;
    @Autowired FechaRepository fechas;
    @Autowired ResultadoFechaRepository resultados;
    @Autowired PartidoRepository partidos;

    Tienda dealers;
    Tienda antigua;
    Semana semana1;
    Jugador mateo;
    Jugador carlos;

    @BeforeEach
    void setUp() {
        dealers = tiendas.findByRegla(ReglaEnum.DEALERS).orElseThrow();
        antigua = tiendas.findByRegla(ReglaEnum.ANTIGUA).orElseThrow();
        semana1 = em.persist(new Semana(1));
        mateo = em.persist(new Jugador("td-mateo", "Mateo"));
        carlos = em.persist(new Jugador("td-carlos", "Carlos"));
    }

    @Test
    void lasTresTiendasVienenCargadasPorLaMigracion() {
        assertThat(tiendas.findAll())
                .extracting(Tienda::getNombre, Tienda::getRegla)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("Magic Dealers", ReglaEnum.DEALERS),
                        org.assertj.core.groups.Tuple.tuple("Antigua", ReglaEnum.ANTIGUA),
                        org.assertj.core.groups.Tuple.tuple("Card Citadel", ReglaEnum.CITADEL));
    }

    @Test
    void guardaUnaFechaConResultadosYPartidos() {
        Fecha fecha = em.persist(new Fecha("tid-1", dealers, semana1, EstadoFecha.TERMINADA, null));
        em.persist(new ResultadoFecha(fecha, mateo, 1, 9, new BigDecimal("0.6250"), false));
        em.persist(new ResultadoFecha(fecha, carlos, 2, 6, new BigDecimal("0.5000"), false));
        em.persist(new Partido(fecha, 1, mateo, carlos, mateo, false));
        em.persist(new Partido(fecha, 2, carlos, null, carlos, false)); // bye
        em.flush();
        em.clear();

        assertThat(resultados.findByFechaIdOrderByPosicion(fecha.getId()))
                .extracting(r -> r.getJugador().getNombre(), ResultadoFecha::getPuntos, ResultadoFecha::getDatoOponente)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Mateo", 9, new BigDecimal("0.6250")),
                        org.assertj.core.groups.Tuple.tuple("Carlos", 6, new BigDecimal("0.5000")));
        assertThat(partidos.findByFechaIdOrderByRonda(fecha.getId()))
                .extracting(Partido::esBye)
                .containsExactly(false, true);
    }

    @Test
    void unaFechaNoJugadaNoTieneTid() {
        Fecha noJugada = em.persistAndFlush(Fecha.noJugada(antigua, semana1, null));

        assertThat(noJugada.getTid()).isNull();
        assertThat(noJugada.isDefinitiva()).isTrue();
    }

    @Test
    void unaFechaJugadaSinTidSeRechaza() {
        assertThatThrownBy(() -> fechas.saveAndFlush(
                new Fecha(null, dealers, semana1, EstadoFecha.EN_CURSO, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void noPuedeHaberDosFechasDeLaMismaTiendaEnUnaSemana() {
        fechas.saveAndFlush(new Fecha("tid-1", dealers, semana1, EstadoFecha.TERMINADA, null));

        assertThatThrownBy(() -> fechas.saveAndFlush(
                new Fecha("tid-2", dealers, semana1, EstadoFecha.PROXIMA, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void elGanadorTieneQueSerUnoDeLosDosJugadores() {
        Jugador otro = em.persist(new Jugador("td-otro", "Otro"));
        Fecha fecha = em.persist(new Fecha("tid-1", dealers, semana1, EstadoFecha.EN_CURSO, null));

        assertThatThrownBy(() -> partidos.saveAndFlush(new Partido(fecha, 1, mateo, carlos, otro, true)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void borrarUnaFechaBorraSusResultadosYPartidos() {
        Fecha fecha = em.persist(new Fecha("tid-1", dealers, semana1, EstadoFecha.TERMINADA, null));
        em.persist(new ResultadoFecha(fecha, mateo, 1, 9, null, false));
        em.persist(new Partido(fecha, 1, mateo, carlos, null, false)); // empate
        em.flush();
        em.clear();

        fechas.deleteById(fecha.getId());
        em.flush();

        assertThat(resultados.count()).isZero();
        assertThat(partidos.count()).isZero();
    }
}
