package com.lairen.torneo.service.tabla;

import java.util.List;

/** Una fecha terminada con su standing. Las fechas se pasan en orden cronológico. */
public record FechaParaTabla(long fechaId, List<ResultadoEnFecha> resultados) {
}
