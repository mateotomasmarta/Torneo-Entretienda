package com.lairen.torneo.dto;

import com.lairen.torneo.entity.RolUsuario;
import java.time.Instant;

/**
 * @param token    JWT para mandar en cada pedido del panel: "Authorization: Bearer {token}"
 * @param tipo     siempre "Bearer"
 * @param expiraEn cuándo vence el token
 * @param rol      ADMIN (todo el panel) o TIENDA (solo su tienda)
 * @param tienda   la tienda del usuario, o null si es admin
 */
public record LoginResponse(String token, String tipo, Instant expiraEn, RolUsuario rol, TiendaRef tienda) {

    public record TiendaRef(long id, String nombre) {
    }
}
