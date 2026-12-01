package com.lairen.torneo.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.lairen.torneo.TestcontainersConfiguration;
import com.lairen.torneo.client.TopDeckClient;
import com.lairen.torneo.client.TopDeckNoDisponibleException;
import com.lairen.torneo.client.TorneoNoEncontradoException;
import com.lairen.torneo.client.dto.TopDeckInfo;
import com.lairen.torneo.client.dto.TopDeckStanding;
import com.lairen.torneo.client.dto.TopDeckTorneo;
import com.lairen.torneo.entity.Jugador;
import com.lairen.torneo.entity.ReglaEnum;
import com.lairen.torneo.repository.JugadorRepository;
import com.lairen.torneo.repository.TiendaRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** Endpoints de admin y formato de errores, con la app completa, Postgres real y TopDeck simulado. */
@SpringBootTest(properties = {
        "torneo.sync.habilitada=false",
        "seguridad.admins[0].usuario=admin",
        "seguridad.admins[0].clave=clave-del-admin-123",
        "seguridad.admins[1].usuario=",
        "seguridad.admins[1].clave=",
        "resilience4j.ratelimiter.instances.login.limit-for-period=1000",
        "resilience4j.retry.instances.topdeck.max-attempts=1"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminControllerTest {

    static final String TID = "lairen-dealers-1";

    @MockitoBean TopDeckClient topdeck;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired TiendaRepository tiendas;
    @Autowired JugadorRepository jugadores;
    @Autowired TransactionTemplate tx;

    String token;
    long dealers;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("delete from partido");
        jdbc.update("delete from resultado_fecha");
        jdbc.update("delete from fecha");
        jdbc.update("delete from semana");
        jdbc.update("delete from jugador");
        dealers = tiendas.buscarPorRegla(ReglaEnum.DEALERS).orElseThrow().getId();
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"clave-del-admin-123\"}"))
                .andReturn().getResponse().getContentAsString();
        token = JsonPath.read(json, "$.token");
    }

    ResultActions postAdmin(String url, String json) throws Exception {
        return mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions deleteAdmin(String url) throws Exception {
        return mvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    static TopDeckInfo info(String status) {
        return new TopDeckInfo(TID, "Lairen Semana 1", "Lairen: La Historia", "", 1764295200L, null, status);
    }

    void topdeckConTorneoTerminado() {
        when(topdeck.obtenerInfo(TID)).thenReturn(info("Complete"));
        when(topdeck.obtenerTorneo(TID)).thenReturn(new TopDeckTorneo(null, List.of(
                new TopDeckStanding(1, "Mateo", "td-mateo", 9, null, new BigDecimal("0.5")),
                new TopDeckStanding(2, "Carlos", "td-carlos", 6, null, new BigDecimal("0.5"))), List.of()));
    }

    String altaJson(String link, int semana) {
        return "{\"link\":\"" + link + "\",\"tiendaId\":" + dealers + ",\"semana\":" + semana + "}";
    }

    long alta() throws Exception {
        topdeckConTorneoTerminado();
        String json = postAdmin("/api/admin/fechas", altaJson("https://topdeck.gg/event/" + TID, 1))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    // ------------------------------------------------------------------ fechas

    @Test
    void altaDeFechaDevuelve201ConLaFechaYQuienLaCargo() throws Exception {
        topdeckConTorneoTerminado();

        postAdmin("/api/admin/fechas", altaJson("https://topdeck.gg/event/" + TID, 1))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, org.hamcrest.Matchers.startsWith("/api/fechas/")))
                .andExpect(jsonPath("$.tid").value(TID))
                .andExpect(jsonPath("$.tienda").value("Magic Dealers"))
                .andExpect(jsonPath("$.semana").value(1))
                .andExpect(jsonPath("$.estado").value("TERMINADA"))
                .andExpect(jsonPath("$.definitiva").value(true))
                .andExpect(jsonPath("$.dia").value("2025-11-27"))
                .andExpect(jsonPath("$.cargadaPor").value("admin"));
    }

    @Test
    void unLinkQueNoEsDeTopDeckDa400() throws Exception {
        postAdmin("/api/admin/fechas", altaJson("https://otrositio.com/x", 1))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Dato inválido"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void siTopDeckNoEncuentraElTorneoElLinkEsInvalido() throws Exception {
        when(topdeck.obtenerInfo(anyString())).thenThrow(new TorneoNoEncontradoException("404"));

        postAdmin("/api/admin/fechas", altaJson("no-existe", 1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Link inválido"));
    }

    @Test
    void siTopDeckEstaCaidoDa503() throws Exception {
        when(topdeck.obtenerInfo(anyString())).thenThrow(new TopDeckNoDisponibleException("500"));

        postAdmin("/api/admin/fechas", altaJson(TID, 1))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("TopDeck no disponible"));
    }

    @Test
    void unAltaConCamposFaltantesDa400ConElErrorDeCadaCampo() throws Exception {
        postAdmin("/api/admin/fechas", "{\"link\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.link").exists())
                .andExpect(jsonPath("$.errores.tiendaId").exists())
                .andExpect(jsonPath("$.errores.semana").exists());
    }

    @Test
    void unJsonMalFormadoDa400() throws Exception {
        postAdmin("/api/admin/fechas", "{esto no es json")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void reSincronizarDevuelveLaFechaActualizada() throws Exception {
        long id = alta();

        postAdmin("/api/admin/fechas/" + id + "/sync", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.estado").value("TERMINADA"));
    }

    @Test
    void borrarUnaFechaDa204YDespues404() throws Exception {
        long id = alta();

        deleteAdmin("/api/admin/fechas/" + id).andExpect(status().isNoContent());
        deleteAdmin("/api/admin/fechas/" + id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("No encontrado"));
    }

    // ----------------------------------------------------------------- semanas

    @Test
    void crearSemanaDa201YRepetidaDa400() throws Exception {
        postAdmin("/api/admin/semanas", "{\"numero\":3}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value(3));
        postAdmin("/api/admin/semanas", "{\"numero\":3}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La semana 3 ya existe"));
    }

    @Test
    void unaSemanaSoloSeBorraSiEstaVacia() throws Exception {
        postAdmin("/api/admin/semanas", "{\"numero\":22}").andExpect(status().isCreated());
        deleteAdmin("/api/admin/semanas/22").andExpect(status().isNoContent());

        alta(); // semana 1 con una fecha
        deleteAdmin("/api/admin/semanas/1").andExpect(status().isBadRequest());
        deleteAdmin("/api/admin/semanas/99").andExpect(status().isNotFound());
    }

    @Test
    void marcarNoJugadaDa201ConLaFechaSinTid() throws Exception {
        postAdmin("/api/admin/semanas/2/no-jugada", "{\"tiendaId\":" + dealers + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("NO_JUGADA"))
                .andExpect(jsonPath("$.tid").isEmpty())
                .andExpect(jsonPath("$.semana").value(2));
    }

    // --------------------------------------------------------------- jugadores

    @Test
    void unirVaSiempreAlPrincipalYSeDeshaceConSeparar() throws Exception {
        long[] ids = tx.execute(s -> new long[]{
                jugadores.guardar(new Jugador("td-a", "A")).getId(),
                jugadores.guardar(new Jugador("td-b", "B")).getId(),
                jugadores.guardar(new Jugador("td-c", "C")).getId()});
        long a = ids[0], b = ids[1], c = ids[2];

        // C -> A, y después A -> B: C tiene que quedar apuntando a B (sin cadenas)
        postAdmin("/api/admin/jugadores/merge", "{\"origenId\":" + c + ",\"destinoId\":" + a + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.unidoAId").value(a));
        postAdmin("/api/admin/jugadores/merge", "{\"origenId\":" + a + ",\"destinoId\":" + b + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.unidoAId").value(b));
        Long unidoDeC = jdbc.queryForObject("select unido_a_id from jugador where id = ?", Long.class, c);
        org.assertj.core.api.Assertions.assertThat(unidoDeC).isEqualTo(b);

        // unir B con A (que ya apunta a B) sería unir B consigo mismo
        postAdmin("/api/admin/jugadores/merge", "{\"origenId\":" + b + ",\"destinoId\":" + a + "}")
                .andExpect(status().isBadRequest());

        postAdmin("/api/admin/jugadores/" + a + "/separar", "")
                .andExpect(status().isOk()).andExpect(jsonPath("$.unidoAId").isEmpty());
        postAdmin("/api/admin/jugadores/" + a + "/separar", "").andExpect(status().isBadRequest());
        postAdmin("/api/admin/jugadores/999999/separar", "").andExpect(status().isNotFound());
    }

    @Test
    void listaLasCuentasUnidasConSuPrincipal() throws Exception {
        long[] ids = tx.execute(s -> new long[]{
                jugadores.guardar(new Jugador("td-x", "Xavier")).getId(),
                jugadores.guardar(new Jugador("td-x2", "Xavi segunda cuenta")).getId()});
        long principal = ids[0], duplicada = ids[1];

        getAdmin("/api/admin/jugadores/unidos").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        postAdmin("/api/admin/jugadores/merge", "{\"origenId\":" + duplicada + ",\"destinoId\":" + principal + "}")
                .andExpect(status().isOk());
        getAdmin("/api/admin/jugadores/unidos")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(duplicada))
                .andExpect(jsonPath("$[0].topdeckId").value("td-x2"))
                .andExpect(jsonPath("$[0].principal.id").value(principal))
                .andExpect(jsonPath("$[0].principal.nombre").value("Xavier"));

        postAdmin("/api/admin/jugadores/" + duplicada + "/separar", "").andExpect(status().isOk());
        getAdmin("/api/admin/jugadores/unidos").andExpect(jsonPath("$.length()").value(0));

        // es de admin: sin token, 401
        mvc.perform(get("/api/admin/jugadores/unidos")).andExpect(status().isUnauthorized());
    }

    ResultActions getAdmin(String url) throws Exception {
        return mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    // --------------------------------------------------------------- seguridad

    @Test
    void sinTokenLosEndpointsDeAdminDan401EnFormatoProblemDetail() throws Exception {
        mvc.perform(post("/api/admin/semanas").contentType(MediaType.APPLICATION_JSON).content("{\"numero\":1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.instance").value(endsWith("/api/admin/semanas")));
    }
}
