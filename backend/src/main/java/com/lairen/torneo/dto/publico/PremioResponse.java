package com.lairen.torneo.dto.publico;

import com.lairen.torneo.entity.PremioFecha;

/** El premio de un puesto: "1°: $20.000 en crédito de la tienda". */
public record PremioResponse(int posicion, String descripcion) {

    public static PremioResponse de(PremioFecha p) {
        return new PremioResponse(p.getPosicion(), p.getDescripcion());
    }
}
