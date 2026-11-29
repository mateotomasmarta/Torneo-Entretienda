package com.lairen.torneo.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lairen.torneo.TestcontainersConfiguration;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login, JWT y reglas de acceso, con la app completa y Postgres real. */
@SpringBootTest(properties = {
        "torneo.sync.habilitada=false",
        "seguridad.admins[0].usuario=admin",
        "seguridad.admins[0].clave=clave-del-admin-123",
        "seguridad.admins[1].usuario=",
        "seguridad.admins[1].clave=",
        "resilience4j.ratelimiter.instances.login.limit-for-period=1000"
})
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, SeguridadTest.EndpointDeAdmin.class})
class SeguridadTest {

    /** Un endpoint de admin cualquiera, para probar el acceso (los reales llegan en T8). */
    @TestConfiguration
    @RestController
    static class EndpointDeAdmin {
        @GetMapping("/api/admin/prueba")
        String prueba(Authentication auth) {
            return "hola " + auth.getName();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JwtEncoder encoder;

    String login(String usuario, String clave) throws Exception {
        String json = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"password\":\"" + clave + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(json, "$.token");
    }

    String token(JwtEncoder conEncoder, Instant vence, List<String> roles) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(TokenService.EMISOR).subject("admin")
                .issuedAt(vence.minusSeconds(3600)).expiresAt(vence)
                .claim(TokenService.CLAIM_ROLES, roles)
                .build();
        return conEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Test
    void elLoginCorrectoDevuelveUnTokenBearerQueVenceEn12Horas() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"clave-del-admin-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEn").exists());
    }

    @Test
    void conElTokenSeEntraAUnEndpointDeAdmin() throws Exception {
        String token = login("admin", "clave-del-admin-123");

        mvc.perform(get("/api/admin/prueba").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("hola admin"));
    }

    @Test
    void sinTokenUnEndpointDeAdminDa401() throws Exception {
        mvc.perform(get("/api/admin/prueba")).andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenFirmadoConOtraClaveDa401() throws Exception {
        JwtEncoder otro = new NimbusJwtEncoder(new ImmutableSecret<>(
                JwtConfig.clave("una-clave-distinta-de-la-del-servidor-xyz")));
        String falso = token(otro, Instant.now().plusSeconds(3600), List.of("ADMIN"));

        mvc.perform(get("/api/admin/prueba").header(HttpHeaders.AUTHORIZATION, "Bearer " + falso))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenVencidoDa401() throws Exception {
        String vencido = token(encoder, Instant.now().minusSeconds(120), List.of("ADMIN"));

        mvc.perform(get("/api/admin/prueba").header(HttpHeaders.AUTHORIZATION, "Bearer " + vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unTokenSinRolAdminDa403() throws Exception {
        String sinRol = token(encoder, Instant.now().plusSeconds(3600), List.of());

        mvc.perform(get("/api/admin/prueba").header(HttpHeaders.AUTHORIZATION, "Bearer " + sinRol))
                .andExpect(status().isForbidden());
    }

    @Test
    void claveIncorrectaYUsuarioInexistenteDanElMismo401() throws Exception {
        String claveMala = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String noExiste = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nadie\",\"password\":\"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(claveMala).isEqualTo(noExiste);
    }

    @Test
    void unLoginSinDatosDa400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void losGetPublicosNoPidenToken() throws Exception {
        // todavía no existe el endpoint (llega en T9): lo importante es que no pide autenticación
        mvc.perform(get("/api/tablas/general")).andExpect(status().isNotFound());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void escribirFueraDeAdminSeRechaza() throws Exception {
        mvc.perform(post("/api/fechas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
