package com.lairen.torneo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Alta de una fecha (RF-01).
 *
 * @param link     link de TopDeck (https://topdeck.gg/event/...) o el TID solo
 * @param tiendaId tienda donde se jugó
 * @param semana   número de semana; si no existe, se crea
 */
public record AltaFechaRequest(@NotBlank String link, @NotNull Long tiendaId, @NotNull @Positive Integer semana) {
}
