package com.lairen.torneo.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lairen.torneo.TestcontainersConfiguration;
import com.lairen.torneo.entity.Usuario;
import com.lairen.torneo.repository.UsuarioRepository;
import com.lairen.torneo.security.SeguridadProperties.Admin;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, UsuarioRepository.class})
class InicializadorAdminsTest {

    @Autowired UsuarioRepository usuarios;
    final PasswordEncoder encoder = new BCryptPasswordEncoder();

    void arrancarCon(Admin... admins) {
        SeguridadProperties props = new SeguridadProperties(
                new SeguridadProperties.Jwt("x".repeat(32), Duration.ofHours(12)), List.of(admins));
        new InicializadorAdmins(props, usuarios, encoder).run(null);
        usuarios.flush();
    }

    @Test
    void creaLosAdminsConLaContraseniaHasheada() {
        arrancarCon(new Admin("ana", "clave-de-ana"), new Admin("beto", "clave-de-beto"));

        Usuario ana = usuarios.buscarPorUsername("ana").orElseThrow();
        assertThat(ana.getPasswordHash()).isNotEqualTo("clave-de-ana").startsWith("$2");
        assertThat(encoder.matches("clave-de-ana", ana.getPasswordHash())).isTrue();
        assertThat(usuarios.contar()).isEqualTo(2);
    }

    @Test
    void siCambiaLaVariableSeActualizaLaContrasenia() {
        arrancarCon(new Admin("ana", "clave-vieja"));
        arrancarCon(new Admin("ana", "clave-nueva"));

        Usuario ana = usuarios.buscarPorUsername("ana").orElseThrow();
        assertThat(encoder.matches("clave-nueva", ana.getPasswordHash())).isTrue();
        assertThat(usuarios.contar()).isEqualTo(1);
    }

    @Test
    void siLaContraseniaNoCambiaNoSeVuelveAHashear() {
        arrancarCon(new Admin("ana", "misma-clave"));
        String hash = usuarios.buscarPorUsername("ana").orElseThrow().getPasswordHash();

        arrancarCon(new Admin("ana", "misma-clave"));

        assertThat(usuarios.buscarPorUsername("ana").orElseThrow().getPasswordHash()).isEqualTo(hash);
    }

    @Test
    void unAdminConVariablesIncompletasSeSaltea() {
        arrancarCon(new Admin("ana", "clave-de-ana"), new Admin("beto", ""), new Admin(null, "x"));

        assertThat(usuarios.contar()).isEqualTo(1);
    }

    @Test
    void sinJwtSecretOConUnoCortoLaAppNoArranca() {
        assertThatThrownBy(() -> JwtConfig.clave(null)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> JwtConfig.clave("corto")).isInstanceOf(IllegalStateException.class);
        assertThat(JwtConfig.clave("x".repeat(32))).isNotNull();
    }
}
