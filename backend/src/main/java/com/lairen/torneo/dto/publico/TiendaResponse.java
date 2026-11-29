package com.lairen.torneo.dto.publico;

import com.lairen.torneo.entity.ReglaEnum;

public record TiendaResponse(long id, String nombre, ReglaEnum regla) {
}
