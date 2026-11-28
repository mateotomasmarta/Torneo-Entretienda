package com.lairen.torneo.service.sync;

import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.service.FechaService;
import com.lairen.torneo.service.TorneoProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sincroniza automáticamente con TopDeck cada "torneo.sync.intervalo" (RNF-03):
 * - las fechas en curso;
 * - las terminadas a las que les falta la sincronización final (por si falló);
 * - las próximas, solo si ya pasó su inicio o falta menos de "torneo.sync.anticipacion-proximas".
 * Las terminadas y definitivas no se vuelven a consultar. Un error en una fecha se registra en
 * el log y no corta las demás (RNF-04).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "torneo.sync", name = "habilitada", havingValue = "true", matchIfMissing = true)
public class SincronizadorProgramado {

    private final FechaRepository fechas;
    private final FechaService fechaService;
    private final TorneoProperties props;

    @Scheduled(fixedDelayString = "${torneo.sync.intervalo}", initialDelayString = "${torneo.sync.intervalo}")
    public void ejecutar() {
        ciclo(Instant.now());
    }

    /** @return cuántas fechas se sincronizaron bien */
    int ciclo(Instant ahora) {
        List<Fecha> pendientes = pendientes(ahora);
        int bien = 0;
        for (Fecha fecha : pendientes) {
            try {
                fechaService.sincronizar(fecha.getId());
                bien++;
            } catch (Exception e) {
                log.warn("No se pudo sincronizar la fecha {} ({}): {}", fecha.getId(), fecha.getTid(), e.getMessage());
            }
        }
        if (!pendientes.isEmpty()) {
            log.info("Sincronización: {} de {} fechas", bien, pendientes.size());
        }
        return bien;
    }

    List<Fecha> pendientes(Instant ahora) {
        Duration anticipacion = props.sync().anticipacionProximas();
        List<Fecha> pendientes = new ArrayList<>(fechas.listarPorEstado(EstadoFecha.EN_CURSO));
        fechas.listarPorEstado(EstadoFecha.TERMINADA).stream()
                .filter(f -> !f.isDefinitiva())
                .forEach(pendientes::add);
        fechas.listarPorEstado(EstadoFecha.PROXIMA).stream()
                .filter(f -> f.getInicio() == null || !ahora.isBefore(f.getInicio().minus(anticipacion)))
                .forEach(pendientes::add);
        return pendientes;
    }
}
