package com.lairen.torneo.service;

import com.lairen.torneo.client.TopDeckClient;
import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import com.lairen.torneo.dto.FechaResponse;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.service.sync.EstadoTopDeck;
import com.lairen.torneo.service.sync.SincronizacionPersistencia;
import com.lairen.torneo.service.sync.Tid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Alta, sincronización, fecha no jugada y borrado de fechas (RF-01 a RF-05, RF-07, RF-09).
 *
 * Las llamadas a TopDeck se hacen acá, FUERA de una transacción; lo que llega se escribe en
 * SincronizacionPersistencia, en una transacción corta.
 */
@Service
@RequiredArgsConstructor
public class FechaService {

    private final TopDeckClient topdeck;
    private final FechaRepository fechas;
    private final SincronizacionPersistencia persistencia;
    private final TorneoProperties props;

    /**
     * Alta de una fecha pegando el link o el TID (RF-01). Valida contra TopDeck que exista, que sea
     * de Lairen y que no esté cargada (RF-02). Si ya empezó o terminó, la sincroniza en el momento.
     *
     * @return id de la fecha creada
     * @throws com.lairen.torneo.client.TorneoNoEncontradoException si TopDeck no la encuentra
     */
    public long alta(String linkOTid, long tiendaId, int numeroSemana, Long usuarioId) {
        String tid = Tid.extraer(linkOTid);
        if (fechas.existeTid(tid)) {
            throw new DatoInvalidoException("El torneo " + tid + " ya está cargado");
        }

        TopDeckInfo info = topdeck.obtenerInfo(tid);
        if (!props.juego().equals(info.game())) {
            throw new DatoInvalidoException("El torneo " + tid + " no es de " + props.juego()
                    + " (es de " + info.game() + ")");
        }
        return persistencia.crear(tid, tiendaId, numeroSemana, usuarioId, info, traerSiEmpezo(tid, info));
    }

    /** Sincroniza una fecha con TopDeck: la usan el sincronizador programado y el admin (RF-07). */
    public void sincronizar(long fechaId) {
        Fecha fecha = fechas.buscarPorId(fechaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la fecha " + fechaId));
        if (fecha.getEstado() == EstadoFecha.NO_JUGADA) {
            throw new DatoInvalidoException("Una fecha no jugada no tiene torneo en TopDeck para sincronizar");
        }
        TopDeckInfo info = topdeck.obtenerInfo(fecha.getTid());
        persistencia.aplicar(fechaId, info, traerSiEmpezo(fecha.getTid(), info));
    }

    /** Una fecha lista para devolver en la API. */
    @Transactional(readOnly = true)
    public FechaResponse resumen(long fechaId) {
        return fechas.buscarConDetalle(fechaId)
                .map(FechaResponse::de)
                .orElseThrow(() -> new NoEncontradoException("No existe la fecha " + fechaId));
    }

    /** Igual que {@link #resumen}, para el panel de una tienda (sin nombres de admin). */
    @Transactional(readOnly = true)
    public FechaResponse resumenParaTienda(long fechaId) {
        return fechas.buscarConDetalle(fechaId)
                .map(FechaResponse::paraTienda)
                .orElseThrow(() -> new NoEncontradoException("No existe la fecha " + fechaId));
    }

    /** La tienda no hizo su fecha esa semana (RF-09). Devuelve el id de la fecha. */
    public long marcarNoJugada(long tiendaId, int numeroSemana, Long usuarioId) {
        return persistencia.marcarNoJugada(tiendaId, numeroSemana, usuarioId);
    }

    /** Borra una fecha con sus resultados y partidos (RF-07). */
    public void borrar(long fechaId) {
        persistencia.borrar(fechaId);
    }

    /** Standings y rondas, solo si el torneo ya empezó (antes no hay nada que traer). */
    private TopDeckTorneo traerSiEmpezo(String tid, TopDeckInfo info) {
        return EstadoTopDeck.aEstadoFecha(info.status()) == EstadoFecha.PROXIMA
                ? null
                : topdeck.obtenerTorneo(tid);
    }
}
