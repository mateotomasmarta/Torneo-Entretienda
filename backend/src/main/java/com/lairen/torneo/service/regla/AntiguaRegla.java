package com.lairen.torneo.service.regla;

import com.lairen.torneo.entity.ReglaEnum;
import org.springframework.stereotype.Component;

/** Antigua: se descartan las 2 peores fechas. */
@Component
public class AntiguaRegla implements ReglaTienda {

    @Override
    public ReglaEnum tipo() {
        return ReglaEnum.ANTIGUA;
    }

    @Override
    public int puntosPorAsistencia() {
        return 0;
    }

    @Override
    public int fechasADescartar() {
        return 2;
    }
}
