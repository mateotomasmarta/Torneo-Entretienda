package com.lairen.torneo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Alta de una fecha desde el panel de una tienda: la tienda es la del usuario.
 *
 * @param link   link de TopDeck (https://topdeck.gg/event/...) o el TID solo
 * @param semana número de semana (la original, si es una fecha atrasada); si no existe, se crea
 */
public record AltaFechaTiendaRequest(@NotBlank String link, @NotNull @Positive Integer semana) {
}
