package com.lairen.torneo.dto;

import java.time.Instant;

/**
 * @param token    JWT para mandar en cada pedido de admin: "Authorization: Bearer {token}"
 * @param tipo     siempre "Bearer"
 * @param expiraEn cuándo vence el token
 */
public record LoginResponse(String token, String tipo, Instant expiraEn) {
}
