package com.lairen.torneo.dto;

import com.lairen.torneo.entity.Usuario;

/** Un usuario de tienda, como lo ve el admin (nunca la contraseña). */
public record UsuarioResponse(long id, String username, long tiendaId, String tienda) {

    /** El usuario tiene que venir con su tienda ya cargada. */
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getUsername(), u.getTienda().getId(), u.getTienda().getNombre());
    }
}
