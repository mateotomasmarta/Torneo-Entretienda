package com.lairen.torneo.service.regla;

import com.lairen.torneo.entity.ReglaEnum;
import org.springframework.stereotype.Component;

/** Magic Dealers: +1 por asistencia y se descarta la peor fecha (contando el +1). */
@Component
public class DealersRegla implements ReglaTienda {

    @Override
    public ReglaEnum tipo() {
        return ReglaEnum.DEALERS;
    }

    @Override
    public int puntosPorAsistencia() {
        return 1;
    }

    @Override
    public int fechasADescartar() {
        return 1;
    }
}
