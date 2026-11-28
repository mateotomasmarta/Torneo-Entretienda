package com.lairen.torneo.service.regla;

import com.lairen.torneo.entity.ReglaEnum;
import org.springframework.stereotype.Component;

/** Card Citadel: se suman todas las fechas, sin descarte. */
@Component
public class CitadelRegla implements ReglaTienda {

    @Override
    public ReglaEnum tipo() {
        return ReglaEnum.CITADEL;
    }

    @Override
    public int puntosPorAsistencia() {
        return 0;
    }

    @Override
    public int fechasADescartar() {
        return 0;
    }
}
