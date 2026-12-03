package com.lairen.torneo.security;

import com.lairen.torneo.repository.TokenRevocadoRepository;
import com.lairen.torneo.repository.UsuarioRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Firma (en el login) y validación (en cada pedido de admin) de los JWT, con HS256. */
@Configuration
public class JwtConfig {

    /** HS256 necesita una clave de al menos 256 bits. */
    static final int LARGO_MINIMO_SECRETO = 32;

    @Bean
    SecretKey claveJwt(SeguridadProperties props) {
        return clave(props.jwt().secreto());
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
    }

    /**
     * Solo HS256 (rechaza "none" y cualquier otro algoritmo), con firma, vencimiento y emisor
     * ("torneo-lairen"), y además que la sesión siga vigente en la base (ValidadorTokenVigente).
     */
    @Bean
    JwtDecoder jwtDecoder(SecretKey claveJwt, UsuarioRepository usuarios, TokenRevocadoRepository revocados,
                          TransactionOperations transaccion) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(claveJwt).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(TokenService.EMISOR),
                new ValidadorTokenVigente(usuarios, revocados, transaccion)));
        return decoder;
    }

    /** Sin un secreto válido la app no arranca: mejor fallar en el deploy que correr con uno débil. */
    static SecretKey clave(String secreto) {
        if (secreto == null || secreto.length() < LARGO_MINIMO_SECRETO) {
            throw new IllegalStateException("Falta la variable JWT_SECRET o tiene menos de "
                    + LARGO_MINIMO_SECRETO + " caracteres. Ver backend/.env.example.");
        }
        return new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
