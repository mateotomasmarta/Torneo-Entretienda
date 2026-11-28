package com.lairen.torneo.client.dto;

/**
 * Respuesta de GET /v2/tournaments/{TID}/info.
 *
 * @param status    "Not Started", "Ongoing" o "Complete"
 * @param startDate fecha de inicio en segundos Unix
 * @param endDate   fin programado (o real, si terminó) en segundos Unix; puede ser null
 */
public record TopDeckInfo(
        String tid,
        String name,
        String game,
        String format,
        Long startDate,
        Long endDate,
        String status) {

    public static final String NO_EMPEZADO = "Not Started";
    public static final String EN_CURSO = "Ongoing";
    public static final String TERMINADO = "Complete";
}
