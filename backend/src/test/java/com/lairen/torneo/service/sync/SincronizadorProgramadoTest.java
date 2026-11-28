package com.lairen.torneo.service.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lairen.torneo.client.TopDeckNoDisponibleException;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.service.FechaService;
import com.lairen.torneo.service.TorneoProperties;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Qué fechas consulta el sincronizador programado, sin base ni red (Mockito). */
class SincronizadorProgramadoTest {

    static final Instant AHORA = Instant.parse("2026-11-28T20:00:00Z");

    FechaRepository fechas = mock(FechaRepository.class);
    FechaService fechaService = mock(FechaService.class);
    SincronizadorProgramado sincronizador;

    @BeforeEach
    void setUp() {
        TorneoProperties props = new TorneoProperties("Lairen: La Historia", ZoneId.of("UTC"),
                new TorneoProperties.Sync(true, Duration.ofSeconds(60), Duration.ofHours(1)));
        sincronizador = new SincronizadorProgramado(fechas, fechaService, props);
        when(fechas.listarPorEstado(EstadoFecha.EN_CURSO)).thenReturn(List.of());
        when(fechas.listarPorEstado(EstadoFecha.TERMINADA)).thenReturn(List.of());
        when(fechas.listarPorEstado(EstadoFecha.PROXIMA)).thenReturn(List.of());
    }

    static Fecha fecha(long id, EstadoFecha estado, boolean definitiva, Instant inicio) {
        Fecha f = new Fecha("tid-" + id, null, null, estado, null);
        ReflectionTestUtils.setField(f, "id", id);
        f.setDefinitiva(definitiva);
        f.setInicio(inicio);
        return f;
    }

    @Test
    void consultaEnCursoTerminadasSinCierreYProximasQueEstanPorEmpezar() {
        Fecha enCurso = fecha(1, EstadoFecha.EN_CURSO, false, null);
        Fecha terminadaDefinitiva = fecha(2, EstadoFecha.TERMINADA, true, null);
        Fecha terminadaSinCierre = fecha(3, EstadoFecha.TERMINADA, false, null);
        Fecha proximaEnMediaHora = fecha(4, EstadoFecha.PROXIMA, false, AHORA.plus(Duration.ofMinutes(30)));
        Fecha proximaManiana = fecha(5, EstadoFecha.PROXIMA, false, AHORA.plus(Duration.ofDays(1)));
        Fecha proximaAtrasada = fecha(6, EstadoFecha.PROXIMA, false, AHORA.minus(Duration.ofMinutes(10)));
        Fecha proximaSinInicio = fecha(7, EstadoFecha.PROXIMA, false, null);
        when(fechas.listarPorEstado(EstadoFecha.EN_CURSO)).thenReturn(List.of(enCurso));
        when(fechas.listarPorEstado(EstadoFecha.TERMINADA)).thenReturn(List.of(terminadaDefinitiva, terminadaSinCierre));
        when(fechas.listarPorEstado(EstadoFecha.PROXIMA))
                .thenReturn(List.of(proximaEnMediaHora, proximaManiana, proximaAtrasada, proximaSinInicio));

        assertThat(sincronizador.pendientes(AHORA)).extracting(Fecha::getId).containsExactly(1L, 3L, 4L, 6L, 7L);
    }

    @Test
    void unErrorEnUnaFechaNoCortaLasDemas() {
        when(fechas.listarPorEstado(EstadoFecha.EN_CURSO)).thenReturn(List.of(
                fecha(1, EstadoFecha.EN_CURSO, false, null),
                fecha(2, EstadoFecha.EN_CURSO, false, null),
                fecha(3, EstadoFecha.EN_CURSO, false, null)));
        doThrow(new TopDeckNoDisponibleException("TopDeck caído")).when(fechaService).sincronizar(2L);

        assertThat(sincronizador.ciclo(AHORA)).isEqualTo(2);
        verify(fechaService).sincronizar(1L);
        verify(fechaService).sincronizar(2L);
        verify(fechaService).sincronizar(3L);
    }
}
