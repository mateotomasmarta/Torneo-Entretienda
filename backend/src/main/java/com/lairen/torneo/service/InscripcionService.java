package com.lairen.torneo.service;

import com.lairen.torneo.client.TopDeckClient;
import com.lairen.torneo.client.dto.TopDeckStanding;
import com.lairen.torneo.dto.publico.InscriptosResponse;
import com.lairen.torneo.dto.publico.InscriptosResponse.Inscripto;
import com.lairen.torneo.dto.publico.JugadorRef;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.Jugador;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.repository.JugadorRepository;
import java.text.Collator;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Inscriptos a una fecha próxima. Antes de que empiece el torneo, el standing de TopDeck es la lista
 * de inscriptos (todos con 0 puntos). No se guarda en la base: se le pregunta a TopDeck en el momento
 * y la respuesta se guarda un minuto, para que muchas visitas no gasten el límite de la API.
 *
 * La llamada a TopDeck va fuera de toda transacción, así no tiene ocupada una conexión a la base
 * mientras espera.
 */
@Service
public class InscripcionService {

    static final Duration VIGENCIA = Duration.ofMinutes(1);

    private final FechaRepository fechas;
    private final JugadorRepository jugadores;
    private final TopDeckClient topdeck;
    private final TransactionOperations transaccion;
    private final Clock reloj;

    private final Map<String, Guardada> guardadas = new ConcurrentHashMap<>();
    /** Un candado por torneo: si llegan muchos pedidos juntos con la copia vencida, solo uno va a TopDeck. */
    private final Map<String, Object> candados = new ConcurrentHashMap<>();

    private record Guardada(Instant cuando, List<TopDeckStanding> lista) {
    }

    @Autowired
    public InscripcionService(FechaRepository fechas, JugadorRepository jugadores, TopDeckClient topdeck,
                              TransactionOperations transaccion) {
        this(fechas, jugadores, topdeck, transaccion, Clock.systemUTC());
    }

    InscripcionService(FechaRepository fechas, JugadorRepository jugadores, TopDeckClient topdeck,
                       TransactionOperations transaccion, Clock reloj) {
        this.fechas = fechas;
        this.jugadores = jugadores;
        this.topdeck = topdeck;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    public InscriptosResponse inscriptos(long fechaId) {
        String tid = transaccion.execute(estado -> {
            Fecha fecha = fechas.buscarPorId(fechaId)
                    .orElseThrow(() -> new NoEncontradoException("No existe la fecha " + fechaId));
            if (fecha.getEstado() != EstadoFecha.PROXIMA || fecha.getTid() == null) {
                throw new DatoInvalidoException("La inscripción solo está abierta en las fechas próximas");
            }
            return fecha.getTid();
        });

        Guardada guardada = deTopDeck(tid);
        Collator orden = Collator.getInstance(Locale.forLanguageTag("es-AR"));
        orden.setStrength(Collator.PRIMARY);

        List<Inscripto> inscriptos = transaccion.execute(estado -> {
            Map<String, JugadorRef> conocidos = conocidos();
            return guardada.lista().stream()
                    .filter(s -> s.name() != null && !s.name().isBlank())
                    .map(s -> new Inscripto(s.name().trim(), s.id() == null ? null : conocidos.get(s.id())))
                    .sorted(Comparator.comparing(Inscripto::nombre, orden))
                    .toList();
        });
        return new InscriptosResponse(Objects.requireNonNull(inscriptos).size(), inscriptos, guardada.cuando());
    }

    private Guardada deTopDeck(String tid) {
        Guardada guardada = vigente(tid);
        if (guardada != null) {
            return guardada;
        }
        synchronized (candados.computeIfAbsent(tid, k -> new Object())) {
            // otro pedido pudo haberla traído mientras este esperaba el candado
            guardada = vigente(tid);
            if (guardada != null) {
                return guardada;
            }
            Guardada nueva = new Guardada(reloj.instant(), topdeck.obtenerTorneo(tid).standings());
            guardadas.put(tid, nueva);
            return nueva;
        }
    }

    private Guardada vigente(String tid) {
        Guardada guardada = guardadas.get(tid);
        return guardada != null && guardada.cuando().plus(VIGENCIA).isAfter(reloj.instant()) ? guardada : null;
    }

    /** ID de TopDeck → jugador del torneo, siempre su principal si la cuenta fue unida a otra. */
    private Map<String, JugadorRef> conocidos() {
        Map<Long, Jugador> porId = jugadores.listarTodos().stream()
                .collect(Collectors.toMap(Jugador::getId, Function.identity()));
        Map<String, JugadorRef> porTopdeck = new HashMap<>();
        for (Jugador j : porId.values()) {
            Jugador principal = j;
            for (int pasos = 0; principal.getUnidoA() != null && pasos < porId.size(); pasos++) {
                principal = porId.get(principal.getUnidoA().getId());
            }
            porTopdeck.put(j.getTopdeckId(), new JugadorRef(principal.getId(), principal.getNombre()));
        }
        return porTopdeck;
    }
}
