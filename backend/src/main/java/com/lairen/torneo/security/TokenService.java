package com.lairen.torneo.security;

import com.lairen.torneo.entity.Usuario;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Emite el JWT de un admin. Spring Security lo valida solo en cada pedido. */
@Service
@RequiredArgsConstructor
public class TokenService {

    static final String EMISOR = "torneo-lairen";
    static final String CLAIM_ROLES = "roles";
    static final String CLAIM_USUARIO_ID = "uid";
    static final String ROL_ADMIN = "ADMIN";

    private final JwtEncoder encoder;
    private final SeguridadProperties props;

    public record Token(String valor, Instant expiraEn) {
    }

    public Token emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant vence = ahora.plus(props.jwt().duracion());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(usuario.getUsername())
                .issuedAt(ahora)
                .expiresAt(vence)
                .claim(CLAIM_USUARIO_ID, usuario.getId())
                .claim(CLAIM_ROLES, List.of(ROL_ADMIN))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String valor = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Token(valor, vence);
    }
}
