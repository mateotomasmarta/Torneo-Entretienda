package com.lairen.torneo.dto.publico;

/** Un resultado del buscador de jugadores. posicionGeneral es null si no está en la tabla general. */
public record JugadorBusquedaResponse(long id, String nombre, Integer posicionGeneral, int totalGeneral) {
}
