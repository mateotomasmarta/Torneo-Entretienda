package com.lairen.torneo.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Unir dos registros de jugador que son la misma persona (RF-06).
 *
 * @param origenId  el registro que pasa a contarse como el otro
 * @param destinoId el registro que queda como principal
 */
public record MergeRequest(@NotNull Long origenId, @NotNull Long destinoId) {
}
