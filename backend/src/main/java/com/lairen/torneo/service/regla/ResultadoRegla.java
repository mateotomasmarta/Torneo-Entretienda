package com.lairen.torneo.service.regla;

import java.util.List;
import java.util.Set;

/**
 * Resultado de aplicar la regla de una tienda a las fechas de un jugador.
 *
 * @param valores     puntaje que cuenta de cada fecha, en orden (con el +1 de asistencia si aplica;
 *                    0 si fue ausencia)
 * @param descartadas índices de las fechas descartadas (se muestran tachadas en el perfil)
 * @param total       suma de las fechas no descartadas
 */
public record ResultadoRegla(List<Integer> valores, Set<Integer> descartadas, int total) {

    public boolean cuenta(int indice) {
        return !descartadas.contains(indice);
    }
}
