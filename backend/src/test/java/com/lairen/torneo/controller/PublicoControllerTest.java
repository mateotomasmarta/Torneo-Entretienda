package com.lairen.torneo.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lairen.torneo.TestcontainersConfiguration;
import com.lairen.torneo.client.TopDeckClient;
import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckRonda;
import com.lairen.torneo.client.dto.TopDeckRonda.JugadorMesa;
import com.lairen.torneo.client.dto.TopDeckRonda.Mesa;
import com.lairen.torneo.client.dto.TopDeckStanding;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.repository.JugadorRepository;
import com.lairen.torneo.repository.TiendaRepository;
import com.lairen.torneo.service.FechaService;
import com.lairen.torneo.service.JugadorService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Endpoints públicos con datos cargados por el flujo real de alta (TopDeck simulado):
 *
 * Semana 1
 *   Dealers (terminada): Mateo 9, Carlos 6, Lucía 3
 *     R1 Mateo le gana 2-1 a Carlos (mesa 1); Lucía bye
 *     R2 Carlos y Lucía empatan
 *     Finals Mateo le gana 2-0 a Lucía
 *   Antigua (EN CURSO): Carlos 3, Mateo 0
 *     R1 Carlos le gana 2-0 a Mateo; R2 Mateo vs Carlos en juego
 *   Citadel (terminada): "Mateo 2da cuenta" 6, Carlos 3   <- después se une a Mateo
 *     R1 Mateo 2da le gana 2-1 a Carlos
 */
@SpringBootTest(properties = {"torneo.sync.habilitada=false", "resilience4j.retry.instances.topdeck.max-attempts=1"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PublicoControllerTest {

    static final long INICIO = 1764295200L;

    @MockitoBean TopDeckClient topdeck;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired TiendaRepository tiendas;
    @Autowired JugadorRepository jugadores;
    @Autowired FechaService fechaService;
    @Autowired JugadorService jugadorService;

    long dealers, antigua, citadel;
    long fechaDealers, fechaAntigua;
    long mateo, carlos, mateoSegunda;

    static TopDeckStanding fila(int posicion, String id, String nombre, int puntos) {
        return new TopDeckStanding(posicion, nombre, id, puntos, null, new BigDecimal("0.5"));
    }

    static final java.util.Map<String, String> NOMBRES = java.util.Map.of(
            "mateo", "Mateo", "carlos", "Carlos", "lucia", "Lucía", "mateo-2", "Mateo 2da cuenta");

    static Mesa mesa(int numero, String a, String b, String ganador, String status, Integer gg, Integer gp) {
        return new Mesa(String.valueOf(numero),
                List.of(new JugadorMesa(NOMBRES.get(a), a), new JugadorMesa(NOMBRES.get(b), b)),
                null, ganador, status, gg, gp);
    }

    long cargar(String tid, long tienda, String status, TopDeckTorneo torneo) {
        return cargar(tid, tienda, status, torneo, 1);
    }

    long cargar(String tid, long tienda, String status, TopDeckTorneo torneo, int semana) {
        when(topdeck.obtenerInfo(tid))
                .thenReturn(new TopDeckInfo(tid, tid, "Lairen: La Historia", "", INICIO, null, status));
        when(topdeck.obtenerTorneo(tid)).thenReturn(torneo);
        return fechaService.alta(tid, tienda, semana, null);
    }

    @BeforeEach
    void setUp() {
        jdbc.update("delete from partido");
        jdbc.update("delete from resultado_fecha");
        jdbc.update("delete from fecha");
        jdbc.update("delete from semana");
        jdbc.update("delete from jugador");
        dealers = tiendas.buscarPorRegla(ReglaEnum.DEALERS).orElseThrow().getId();
        antigua = tiendas.buscarPorRegla(ReglaEnum.ANTIGUA).orElseThrow().getId();
        citadel = tiendas.buscarPorRegla(ReglaEnum.CITADEL).orElseThrow().getId();

        fechaDealers = cargar("d1", dealers, "Complete", new TopDeckTorneo(null,
                List.of(fila(1, "mateo", "Mateo", 9), fila(2, "carlos", "Carlos", 6), fila(3, "lucia", "Lucía", 3)),
                List.of(new TopDeckRonda("1", List.of(
                                mesa(1, "mateo", "carlos", "mateo", "Completed", 2, 1),
                                new Mesa("Byes", List.of(new JugadorMesa("Lucía", "lucia")), null, null, "Bye"))),
                        new TopDeckRonda("2", List.of(mesa(1, "carlos", "lucia", "Draw", "Completed", null, null))),
                        new TopDeckRonda("Finals", List.of(mesa(1, "mateo", "lucia", "mateo", "Completed", 2, 0))))));
        fechaAntigua = cargar("a1", antigua, "Ongoing", new TopDeckTorneo(null,
                List.of(fila(1, "carlos", "Carlos", 3), fila(2, "mateo", "Mateo", 0)),
                List.of(new TopDeckRonda("1", List.of(mesa(1, "carlos", "mateo", "carlos", "Completed", 2, 0))),
                        new TopDeckRonda("2", List.of(mesa(1, "mateo", "carlos", null, "Active", null, null))))));
        cargar("c1", citadel, "Complete", new TopDeckTorneo(null,
                List.of(fila(1, "mateo-2", "Mateo 2da cuenta", 6), fila(2, "carlos", "Carlos", 3)),
                List.of(new TopDeckRonda("1", List.of(mesa(1, "mateo-2", "carlos", "mateo-2", "Completed", 2, 1))))));

        mateo = jugadores.buscarPorTopdeckId("mateo").orElseThrow().getId();
        carlos = jugadores.buscarPorTopdeckId("carlos").orElseThrow().getId();
        mateoSegunda = jugadores.buscarPorTopdeckId("mateo-2").orElseThrow().getId();
        jugadorService.unir(mateoSegunda, mateo);
    }

    @Test
    void listaLasTiendas() throws Exception {
        mvc.perform(get("/api/tiendas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", contains("Magic Dealers", "Antigua", "Card Citadel")))
                .andExpect(jsonPath("$[*].diaJuego", contains("Lunes", "Martes", "Viernes")))
                .andExpect(jsonPath("$[1].direccion").value("Av. Cabildo 3652, C1429AAU Cdad. Autónoma de Buenos Aires"));
    }

    @Test
    void laTablaGeneralIncluyeLaFechaEnCursoYLasCuentasUnidas() throws Exception {
        // semana abierta (Antigua en curso): sin descarte. Mateo 9 + 0 + 6 = 15; Carlos 6 + 3 + 3 = 12
        mvc.perform(get("/api/tablas/general"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provisoria").value(true))
                .andExpect(jsonPath("$.filas[*].jugador.nombre", contains("Mateo", "Carlos", "Lucía")))
                .andExpect(jsonPath("$.filas[*].total", contains(15, 12, 3)))
                .andExpect(jsonPath("$.filas[0].jugador.id").value(mateo));
    }

    @Test
    void laTablaDeTiendaUsaSuRegla() throws Exception {
        mvc.perform(get("/api/tablas/tiendas/" + dealers))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tienda").value("Magic Dealers"))
                .andExpect(jsonPath("$.regla").value("DEALERS"))
                .andExpect(jsonPath("$.provisoria").value(false))
                .andExpect(jsonPath("$.filas[*].total", contains(10, 7, 4))); // +1 por asistencia

        mvc.perform(get("/api/tablas/tiendas/9999")).andExpect(status().isNotFound());
    }

    @Test
    void listaLasFechasConFiltros() throws Exception {
        mvc.perform(get("/api/fechas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].tid").value("c1")) // la más reciente primero
                .andExpect(jsonPath("$[0].cargadaPor").doesNotExist());
        mvc.perform(get("/api/fechas").param("estado", "EN_CURSO"))
                .andExpect(jsonPath("$[*].tid", contains("a1")))
                .andExpect(jsonPath("$[0].provisoria").value(true));
        mvc.perform(get("/api/fechas").param("tienda", String.valueOf(dealers)))
                .andExpect(jsonPath("$[*].tid", contains("d1")));
    }

    @Test
    void elDetalleDeUnaFechaTraeStandingConRecordYRondas() throws Exception {
        mvc.perform(get("/api/fechas/" + fechaDealers))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fecha.estado").value("TERMINADA"))
                .andExpect(jsonPath("$.rondaActual").value(3))
                .andExpect(jsonPath("$.standing[*].jugador.nombre", contains("Mateo", "Carlos", "Lucía")))
                .andExpect(jsonPath("$.standing[0].record.victorias").value(2))
                .andExpect(jsonPath("$.standing[2].record.byes").value(1))
                .andExpect(jsonPath("$.standing[2].record.empates").value(1))
                .andExpect(jsonPath("$.rondas[*].etiqueta", contains("1", "2", "Finals")))
                .andExpect(jsonPath("$.rondas[0].partidos[0].mesa").value(1))
                .andExpect(jsonPath("$.rondas[0].partidos[0].gamesGanador").value(2))
                .andExpect(jsonPath("$.rondas[0].partidos[1].resultado").value("BYE"))
                .andExpect(jsonPath("$.rondas[1].partidos[0].resultado").value("EMPATE"));
    }

    @Test
    void enLaFechaEnCursoUnPartidoSinResultadoEstaEnJuegoNoEmpatado() throws Exception {
        mvc.perform(get("/api/fechas/" + fechaAntigua))
                .andExpect(jsonPath("$.fecha.provisoria").value(true))
                .andExpect(jsonPath("$.rondaActual").value(2))
                .andExpect(jsonPath("$.rondas[1].partidos[0].resultado").value("EN_JUEGO"));

        mvc.perform(get("/api/fechas/999999")).andExpect(status().isNotFound());
    }

    @Test
    void elBuscadorIgnoraAcentosYNoMuestraCuentasUnidas() throws Exception {
        mvc.perform(get("/api/jugadores").param("buscar", "LUCIA"))
                .andExpect(jsonPath("$[*].nombre", contains("Lucía")))
                .andExpect(jsonPath("$[0].posicionGeneral").value(3));
        mvc.perform(get("/api/jugadores").param("buscar", "mateo"))
                .andExpect(jsonPath("$[*].nombre", contains("Mateo")));
        mvc.perform(get("/api/jugadores"))
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void elPerfilDeUnaCuentaUnidaEsElDelPrincipalConTodosSusDatos() throws Exception {
        mvc.perform(get("/api/jugadores/" + mateoSegunda))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mateo))
                .andExpect(jsonPath("$.nombre").value("Mateo"))
                .andExpect(jsonPath("$.posicionGeneral").value(1))
                .andExpect(jsonPath("$.totalGeneral").value(15))
                .andExpect(jsonPath("$.fechasJugadas").value(3))
                .andExpect(jsonPath("$.fechasDisputadas").value(3))
                // Dealers 2V, Antigua 1D (+1 en juego, no cuenta), Citadel 1V
                .andExpect(jsonPath("$.record.victorias").value(3))
                .andExpect(jsonPath("$.record.derrotas").value(1))
                .andExpect(jsonPath("$.porcentajeVictorias").value(75.0))
                // puntos brutos: Dealers 9 (60 %), Antigua 0, Citadel 6 (40 %)
                .andExpect(jsonPath("$.porTienda[*].puntosBrutos", contains(9, 0, 6)))
                .andExpect(jsonPath("$.porTienda[0].porcentaje").value(60.0))
                .andExpect(jsonPath("$.porTienda[0].totalTabla").value(10))
                .andExpect(jsonPath("$.porTienda[0].posicionTabla").value(1))
                .andExpect(jsonPath("$.porTienda[1].posicionTabla", nullValue())) // Antigua en curso: no entra
                .andExpect(jsonPath("$.historial", hasSize(3)));

        mvc.perform(get("/api/jugadores/999999")).andExpect(status().isNotFound());
    }

    @Test
    void losPartidosDelJugadorSeFiltranPorTienda() throws Exception {
        mvc.perform(get("/api/jugadores/" + mateo + "/partidos").param("tienda", String.valueOf(dealers)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].etiquetaRonda").value("Finals")) // lo más reciente primero
                .andExpect(jsonPath("$[0].rival.nombre").value("Lucía"))
                .andExpect(jsonPath("$[0].resultado").value("VICTORIA"))
                .andExpect(jsonPath("$[0].gamesAFavor").value(2))
                .andExpect(jsonPath("$[0].gamesEnContra").value(0));
        mvc.perform(get("/api/jugadores/" + mateo + "/partidos"))
                .andExpect(jsonPath("$", hasSize(5))); // incluye el de la cuenta unida
    }

    @Test
    void elCaraACaraJuntaLasCuentasUnidas() throws Exception {
        // Mateo-Carlos: Dealers (gana Mateo), Antigua R1 (gana Carlos) y R2 (en juego), Citadel (gana Mateo 2da)
        mvc.perform(get("/api/jugadores/" + mateo + "/vs/" + carlos))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jugador.jugador.nombre").value("Mateo"))
                .andExpect(jsonPath("$.jugador.victorias").value(2))
                .andExpect(jsonPath("$.rival.victorias").value(1))
                .andExpect(jsonPath("$.empates").value(0))
                .andExpect(jsonPath("$.partidos", hasSize(4)));

        mvc.perform(get("/api/jugadores/" + mateo + "/vs/" + mateoSegunda)).andExpect(status().isBadRequest());
    }

    @Test
    void losInscriptosDeUnaFechaProximaSalenDeTopDeck() throws Exception {
        long proxima = cargar("p1", dealers, TopDeckInfo.NO_EMPEZADO, new TopDeckTorneo(null, List.of(), List.of()), 2);
        // ya en TopDeck se anotaron: la 2da cuenta de Mateo (unida), Carlos y alguien que nunca jugó
        when(topdeck.obtenerTorneo("p1")).thenReturn(new TopDeckTorneo(null, List.of(
                fila(1, "nuevo", "Valentina Nueva", 0), fila(2, "mateo-2", "Mateo 2da cuenta", 0),
                fila(3, "carlos", "Carlos", 0)), List.of()));

        mvc.perform(get("/api/fechas/" + proxima + "/inscriptos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(3))
                .andExpect(jsonPath("$.inscriptos[*].nombre", contains("Carlos", "Mateo 2da cuenta", "Valentina Nueva")))
                .andExpect(jsonPath("$.inscriptos[0].jugador.id").value(carlos))
                .andExpect(jsonPath("$.inscriptos[1].jugador.nombre").value("Mateo")) // la cuenta unida va como su principal
                .andExpect(jsonPath("$.inscriptos[2].jugador").value(nullValue()));

        // una fecha que ya empezó no tiene inscripción
        mvc.perform(get("/api/fechas/" + fechaAntigua + "/inscriptos")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/fechas/999999/inscriptos")).andExpect(status().isNotFound());
    }
}
