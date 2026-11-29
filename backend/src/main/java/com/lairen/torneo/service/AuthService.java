package com.lairen.torneo.service;

import com.lairen.torneo.entity.Usuario;
import com.lairen.torneo.repository.UsuarioRepository;
import com.lairen.torneo.security.TokenService;
import com.lairen.torneo.security.TokenService.Token;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Login de los admins. */
@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    /** Hash BCrypt real de una clave cualquiera, para comparar aunque el usuario no exista. */
    private final String hashDeRelleno;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, TokenService tokens) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.tokens = tokens;
        this.hashDeRelleno = encoder.encode("relleno-para-usuarios-inexistentes");
    }

    /**
     * Devuelve un JWT si usuario y contraseña son correctos. Pasa por un rate limiter global
     * (instancia "login") contra la fuerza bruta: si se supera, lanza RequestNotPermitted.
     *
     * @throws CredencialesInvalidasException mismo error si el usuario no existe o la clave está mal
     */
    @RateLimiter(name = "login", fallbackMethod = "demasiadosIntentos")
    public Token login(String username, String password) {
        Optional<Usuario> usuario = usuarios.buscarPorUsername(username);
        // se compara siempre, exista o no el usuario, para no revelar cuáles existen por el tiempo de respuesta
        String hash = usuario.map(Usuario::getPasswordHash).orElse(hashDeRelleno);
        boolean coincide = encoder.matches(password, hash);
        if (usuario.isEmpty() || !coincide) {
            throw new CredencialesInvalidasException();
        }
        return tokens.emitir(usuario.get());
    }

    /** Lo llama el rate limiter cuando no hay cupo (solo para RequestNotPermitted). */
    @SuppressWarnings("unused")
    private Token demasiadosIntentos(String username, String password, RequestNotPermitted e) {
        throw new DemasiadosIntentosException();
    }
}
