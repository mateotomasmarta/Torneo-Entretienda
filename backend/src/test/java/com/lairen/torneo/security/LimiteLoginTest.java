package com.lairen.torneo.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lairen.torneo.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Contra la fuerza bruta: pasado el límite de intentos por minuto, el login responde 429. */
@SpringBootTest(properties = {
        "torneo.sync.habilitada=false",
        "resilience4j.ratelimiter.instances.login.limit-for-period=3",
        "resilience4j.ratelimiter.instances.login.limit-refresh-period=1h"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LimiteLoginTest {

    @Autowired MockMvc mvc;

    @Test
    void pasadoElLimiteDeIntentosElLoginDa429() throws Exception {
        for (int i = 0; i < 3; i++) {
            intento().andExpect(status().isUnauthorized());
        }
        intento().andExpect(status().isTooManyRequests());
    }

    org.springframework.test.web.servlet.ResultActions intento() throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"atacante\",\"password\":\"adivinando\"}"));
    }
}
