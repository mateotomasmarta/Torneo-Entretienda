package com.lairen.torneo.service;

import com.lairen.torneo.dto.PremiosRequest.Premio;
import com.lairen.torneo.dto.publico.PremioResponse;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.PremioFecha;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.repository.PremioFechaRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Premios de cada fecha por puesto. Solo se muestran: no cambian puntos ni tablas. */
@Service
@RequiredArgsConstructor
@Transactional
public class PremioService {

    private final FechaRepository fechas;
    private final PremioFechaRepository premios;

    @Transactional(readOnly = true)
    public List<PremioResponse> de(long fechaId) {
        return premios.listarPorFecha(fechaId).stream().map(PremioResponse::de).toList();
    }

    /** Reemplaza los premios de la fecha (una lista vacía los borra). */
    public List<PremioResponse> guardar(long fechaId, List<Premio> nuevos) {
        Fecha fecha = fechas.buscarPorId(fechaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la fecha " + fechaId));
        if (fecha.getEstado() == EstadoFecha.NO_JUGADA) {
            throw new DatoInvalidoException("Una fecha no jugada no tiene premios");
        }
        Set<Integer> puestos = new HashSet<>();
        for (Premio p : nuevos) {
            if (!puestos.add(p.posicion())) {
                throw new DatoInvalidoException("El puesto " + p.posicion() + " está repetido");
            }
        }

        premios.borrarPorFecha(fechaId);
        premios.flush(); // antes de insertar, por la restricción de un premio por puesto
        nuevos.stream()
                .sorted((a, b) -> Integer.compare(a.posicion(), b.posicion()))
                .forEach(p -> premios.guardar(new PremioFecha(fecha, p.posicion(), p.descripcion().trim())));
        return de(fechaId);
    }
}
