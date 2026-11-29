package com.lairen.torneo.dto.publico;

/** Referencia corta a un jugador (siempre el principal, si la cuenta fue unida a otra). */
public record JugadorRef(long id, String nombre) {
}
