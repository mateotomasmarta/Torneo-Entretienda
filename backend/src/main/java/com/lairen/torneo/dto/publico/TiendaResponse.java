package com.lairen.torneo.dto.publico;

import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.entity.Tienda;

/**
 * @param diaJuego  día de la semana en que juega ("Lunes"), o null si no se cargó
 * @param direccion dirección para llegar, o null si no se cargó
 */
public record TiendaResponse(long id, String nombre, ReglaEnum regla, String diaJuego, String direccion) {

    public static TiendaResponse de(Tienda t) {
        return new TiendaResponse(t.getId(), t.getNombre(), t.getRegla(), t.getDiaJuego(), t.getDireccion());
    }
}
