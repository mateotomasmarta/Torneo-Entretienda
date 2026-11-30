package com.lairen.torneo.service.sync;

import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckRonda;
import com.lairen.torneo.client.dto.TopDeckRonda.JugadorMesa;
import com.lairen.torneo.client.dto.TopDeckRonda.Mesa;
import com.lairen.torneo.client.dto.TopDeckStanding;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.Jugador;
import com.lairen.torneo.entity.Partido;
import com.lairen.torneo.entity.ResultadoFecha;
import com.lairen.torneo.entity.Semana;
import com.lairen.torneo.entity.Tienda;
import com.lairen.torneo.entity.Usuario;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.repository.JugadorRepository;
import com.lairen.torneo.repository.PartidoRepository;
import com.lairen.torneo.repository.ResultadoFechaRepository;
import com.lairen.torneo.repository.SemanaRepository;
import com.lairen.torneo.repository.TiendaRepository;
import com.lairen.torneo.repository.UsuarioRepository;
import com.lairen.torneo.service.DatoInvalidoException;
import com.lairen.torneo.service.NoEncontradoException;
import com.lairen.torneo.service.TorneoProperties;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Escribe en la base lo que llega de TopDeck. Todo en una transacción por fecha: si algo falla,
 * la fecha queda como estaba. Las llamadas HTTP se hacen antes, en FechaService, fuera de la
 * transacción.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class SincronizacionPersistencia {

    private static final int LARGO_ETIQUETA_RONDA = 30;

    private final TiendaRepository tiendas;
    private final SemanaRepository semanas;
    private final FechaRepository fechas;
    private final JugadorRepository jugadores;
    private final ResultadoFechaRepository resultados;
    private final PartidoRepository partidos;
    private final UsuarioRepository usuarios;
    private final TorneoProperties props;

    /** Alta de una fecha de TopDeck, con su primera sincronización. Devuelve el id. */
    public long crear(String tid, long tiendaId, int numeroSemana, Long usuarioId,
                      TopDeckInfo info, TopDeckTorneo torneo) {
        Tienda tienda = tienda(tiendaId);
        Semana semana = semanaObtenerOCrear(numeroSemana);
        verificarQueLaTiendaNoTengaFecha(semana, tienda);
        if (fechas.existeTid(tid)) {
            throw new DatoInvalidoException("El torneo " + tid + " ya está cargado");
        }
        Fecha fecha = fechas.guardar(new Fecha(tid, tienda, semana, EstadoFecha.PROXIMA, usuario(usuarioId)));
        aplicar(fecha, info, torneo);
        log.info("Fecha {} dada de alta: {} semana {} ({})", tid, tienda.getNombre(), numeroSemana, fecha.getEstado());
        return fecha.getId();
    }

    /** La tienda no hizo su fecha esa semana (RF-09): vale 0 para todos. Devuelve el id. */
    public long marcarNoJugada(long tiendaId, int numeroSemana, Long usuarioId) {
        Tienda tienda = tienda(tiendaId);
        Semana semana = semanaObtenerOCrear(numeroSemana);
        verificarQueLaTiendaNoTengaFecha(semana, tienda);
        Fecha fecha = fechas.guardar(Fecha.noJugada(tienda, semana, usuario(usuarioId)));
        log.info("{} marcada como no jugada en la semana {}", tienda.getNombre(), numeroSemana);
        return fecha.getId();
    }

    /**
     * Borra la fecha; sus resultados y partidos se borran en cascada (RF-07). Después borra los
     * jugadores que quedaron sin ningún resultado (solo jugaban esa fecha), para que no sigan
     * apareciendo en el buscador.
     */
    public void borrar(long fechaId) {
        Fecha fecha = fechas.buscarPorId(fechaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la fecha " + fechaId));
        fechas.borrar(fecha);
        fechas.flush(); // el borrado en cascada ocurre en la base: hay que enviarlo antes de mirar huérfanos
        int jugadoresBorrados = jugadores.borrarSinResultados();
        log.info("Fecha {} borrada ({} jugadores sin resultados borrados)", fechaId, jugadoresBorrados);
    }

    /** Aplica una sincronización a una fecha existente. */
    public void aplicar(long fechaId, TopDeckInfo info, TopDeckTorneo torneo) {
        Fecha fecha = fechas.buscarPorId(fechaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la fecha " + fechaId));
        aplicar(fecha, info, torneo);
    }

    /**
     * @param torneo standings y rondas; null si el torneo todavía no empezó (no hay nada que traer)
     */
    private void aplicar(Fecha fecha, TopDeckInfo info, TopDeckTorneo torneo) {
        EstadoFecha estado = EstadoTopDeck.aEstadoFecha(info.status());
        fecha.setEstado(estado);
        if (info.startDate() != null) {
            Instant inicio = Instant.ofEpochSecond(info.startDate());
            fecha.setInicio(inicio);
            fecha.setDia(LocalDate.ofInstant(inicio, props.zonaHoraria()));
        }
        fecha.setUltimaSincronizacion(Instant.now());

        if (torneo != null) {
            boolean provisorio = estado != EstadoFecha.TERMINADA;
            // cada sincronización reemplaza lo anterior, sin acumular (RF-04)
            resultados.borrarPorFecha(fecha.getId());
            partidos.borrarPorFecha(fecha.getId());

            Map<String, Jugador> cache = new HashMap<>();
            guardarResultados(fecha, torneo.standings(), provisorio, cache);
            guardarPartidos(fecha, torneo.rounds(), provisorio, cache);
        }

        // queda definitiva con la sincronización hecha después de terminar (RF-05)
        fecha.setDefinitiva(estado == EstadoFecha.TERMINADA && torneo != null);
    }

    private void guardarResultados(Fecha fecha, List<TopDeckStanding> standings, boolean provisorio,
                                   Map<String, Jugador> cache) {
        for (TopDeckStanding s : standings) {
            if (esVacio(s.id()) || s.standing() == null) {
                log.warn("Fecha {}: fila de standing sin id o sin posición, se ignora: {}", fecha.getTid(), s);
                continue;
            }
            Jugador jugador = jugador(s.id(), s.name(), cache);
            int puntos = s.points() == null ? 0 : s.points();
            resultados.guardar(new ResultadoFecha(fecha, jugador, s.standing(), puntos, s.opponentWinRate(), provisorio));
        }
    }

    private void guardarPartidos(Fecha fecha, List<TopDeckRonda> rondas, boolean provisorio,
                                 Map<String, Jugador> cache) {
        List<Integer> orden = OrdenRondas.calcular(rondas.stream().map(TopDeckRonda::round).toList());
        for (int i = 0; i < rondas.size(); i++) {
            String etiqueta = recortar(rondas.get(i).round());
            for (Mesa mesa : rondas.get(i).tables()) {
                Partido partido = partido(fecha, orden.get(i), etiqueta, mesa, provisorio, cache);
                if (partido != null) {
                    partidos.guardar(partido);
                }
            }
        }
    }

    private Partido partido(Fecha fecha, int ronda, String etiqueta, Mesa mesa, boolean provisorio,
                            Map<String, Jugador> cache) {
        List<JugadorMesa> enMesa = mesa.players().stream().filter(p -> !esVacio(p.id())).toList();

        if (enMesa.size() == 1 || (mesa.esBye() && !enMesa.isEmpty())) {
            // bye: cuenta como victoria del jugador que lo tuvo
            Jugador conBye = jugador(enMesa.getFirst().id(), enMesa.getFirst().name(), cache);
            return new Partido(fecha, ronda, etiqueta, conBye, null, conBye, provisorio);
        }
        if (enMesa.size() != 2) {
            log.warn("Fecha {} ronda {}: mesa con {} jugadores, se ignora (solo 1 contra 1)",
                    fecha.getTid(), etiqueta, enMesa.size());
            return null;
        }

        Jugador a = jugador(enMesa.get(0).id(), enMesa.get(0).name(), cache);
        Jugador b = jugador(enMesa.get(1).id(), enMesa.get(1).name(), cache);
        Jugador ganador = null; // empate o partido sin terminar
        if (!mesa.esEmpate() && mesa.winnerId() != null) {
            if (mesa.winnerId().equals(a.getTopdeckId())) {
                ganador = a;
            } else if (mesa.winnerId().equals(b.getTopdeckId())) {
                ganador = b;
            } else {
                log.warn("Fecha {} ronda {}: el ganador {} no está en la mesa", fecha.getTid(), etiqueta,
                        mesa.winnerId());
            }
        }
        Partido partido = new Partido(fecha, ronda, etiqueta, a, b, ganador, provisorio);
        partido.setMesa(mesa.numeroDeMesa());
        partido.setEnJuego(!mesa.terminada());
        if (ganador != null) {
            partido.setGamesGanador(mesa.winnerGames());
            partido.setGamesPerdedor(mesa.loserGames());
        }
        return partido;
    }

    /** Busca el jugador por su ID de TopDeck o lo crea; el nombre se actualiza con el último de TopDeck. */
    private Jugador jugador(String topdeckId, String nombre, Map<String, Jugador> cache) {
        Jugador jugador = cache.computeIfAbsent(topdeckId, id -> jugadores.buscarPorTopdeckId(id)
                .orElseGet(() -> jugadores.guardar(new Jugador(id, esVacio(nombre) ? id : nombre))));
        if (!esVacio(nombre) && !nombre.equals(jugador.getNombre())) {
            jugador.setNombre(nombre);
        }
        return jugador;
    }

    private Tienda tienda(long tiendaId) {
        return tiendas.buscarPorId(tiendaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la tienda " + tiendaId));
    }

    private Semana semanaObtenerOCrear(int numero) {
        if (numero <= 0) {
            throw new DatoInvalidoException("El número de semana tiene que ser mayor que 0");
        }
        return semanas.buscarPorNumero(numero).orElseGet(() -> {
            log.info("Semana {} creada", numero);
            return semanas.guardar(new Semana(numero));
        });
    }

    private void verificarQueLaTiendaNoTengaFecha(Semana semana, Tienda tienda) {
        if (semana.getId() != null && fechas.listarPorSemana(semana.getId()).stream()
                .anyMatch(f -> f.getTienda().equals(tienda))) {
            throw new DatoInvalidoException("La semana " + semana.getNumero() + " ya tiene una fecha de "
                    + tienda.getNombre());
        }
    }

    private Usuario usuario(Long usuarioId) {
        return usuarioId == null ? null : usuarios.referencia(usuarioId);
    }

    private static boolean esVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static String recortar(String etiqueta) {
        String texto = etiqueta == null ? "?" : etiqueta.trim();
        return texto.length() <= LARGO_ETIQUETA_RONDA ? texto : texto.substring(0, LARGO_ETIQUETA_RONDA);
    }
}
