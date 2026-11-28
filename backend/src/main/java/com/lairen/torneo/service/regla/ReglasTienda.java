package com.lairen.torneo.service.regla;

import com.lairen.torneo.entity.ReglaEnum;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Devuelve la estrategia de cada tienda según su ReglaEnum.
 * Spring inyecta todas las implementaciones de ReglaTienda y se arma un mapa por tipo.
 */
@Component
public class ReglasTienda {

    private final Map<ReglaEnum, ReglaTienda> porTipo = new EnumMap<>(ReglaEnum.class);

    public ReglasTienda(List<ReglaTienda> reglas) {
        for (ReglaTienda regla : reglas) {
            ReglaTienda anterior = porTipo.put(regla.tipo(), regla);
            if (anterior != null) {
                throw new IllegalStateException("Dos reglas para " + regla.tipo() + ": "
                        + anterior.getClass().getSimpleName() + " y " + regla.getClass().getSimpleName());
            }
        }
        for (ReglaEnum tipo : ReglaEnum.values()) {
            if (!porTipo.containsKey(tipo)) {
                throw new IllegalStateException("Falta la implementación de ReglaTienda para " + tipo);
            }
        }
    }

    public ReglaTienda de(ReglaEnum tipo) {
        return porTipo.get(tipo);
    }
}
