package com.lairen.torneo.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lairen.torneo.TestcontainersConfiguration;
import com.lairen.torneo.entity.EstadoFecha;
import com.lairen.torneo.entity.Fecha;
import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.repository.FechaRepository;
import com.lairen.torneo.repository.TiendaRepository;
import com.lairen.torneo.service.tabla.FilaTabla;
import com.lairen.torneo.service.tabla.FilaTablaGeneral;
import com.lairen.torneo.service.tabla.TablaGeneral;
import com.lairen.torneo.service.tabla.TablaTienda;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * De punta a punta contra la API REAL de TopDeck: alta de un torneo terminado de Lairen en una
 * base real (Testcontainers) y armado de las tablas. No corre en el build normal:
 *
 *   ./mvnw test -Dtest=AltaRealTest -Dtopdeck.real=true
 */
@EnabledIfSystemProperty(named = "topdeck.real", matches = "true")
@SpringBootTest(properties = "torneo.sync.habilitada=false")
@Import(TestcontainersConfiguration.class)
class AltaRealTest {

    static final String LINK = "https://topdeck.gg/event/" + System.getProperty("topdeck.tid", "mini-liga-2-fecha-4");

    @Autowired FechaService fechaService;
    @Autowired TablaService tablaService;
    @Autowired TiendaRepository tiendas;
    @Autowired FechaRepository fechas;

    @Test
    void altaDeUnTorneoRealYTablas() {
        long citadel = tiendas.buscarPorRegla(ReglaEnum.CITADEL).orElseThrow().getId();

        long id = fechaService.alta(LINK, citadel, 1, null);

        Fecha fecha = fechas.buscarPorId(id).orElseThrow();
        System.out.println("FECHA: " + fecha.getTid() + " " + fecha.getEstado() + " dia=" + fecha.getDia()
                + " definitiva=" + fecha.isDefinitiva());
        assertThat(fecha.getEstado()).isEqualTo(EstadoFecha.TERMINADA);
        assertThat(fecha.isDefinitiva()).isTrue();

        TablaTienda tienda = tablaService.tablaTienda(citadel);
        tienda.filas().forEach(f -> System.out.println("CITADEL " + f.posicion() + ". " + f.nombre()
                + " total=" + f.total() + " oponente=" + f.promedioOponente()));
        assertThat(tienda.filas()).isNotEmpty();
        assertThat(tienda.filas()).extracting(FilaTabla::posicion).startsWith(1);

        TablaGeneral general = tablaService.tablaGeneral();
        general.filas().forEach(f -> System.out.println("GENERAL " + f.posicion() + ". " + f.nombre()
                + " total=" + f.total()));
        assertThat(general.provisoria()).isTrue(); // la semana 1 tiene solo 1 de 3 fechas
        assertThat(general.filas()).extracting(FilaTablaGeneral::total)
                .containsExactlyElementsOf(tienda.filas().stream().map(FilaTabla::total).toList());

        fechaService.borrar(id); // dejar la base como estaba
    }
}
