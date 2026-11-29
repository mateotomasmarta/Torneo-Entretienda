package com.lairen.torneo.controller;

import com.lairen.torneo.dto.LoginRequest;
import com.lairen.torneo.dto.LoginResponse;
import com.lairen.torneo.security.TokenService.Token;
import com.lairen.torneo.service.AuthService;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Autenticación")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService auth;

    @Operation(summary = "Login de admin", description = "Devuelve un JWT para usar en los endpoints /api/admin/**")
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest pedido) {
        try {
            Token token = auth.login(pedido.username(), pedido.password());
            return new LoginResponse(token.valor(), "Bearer", token.expiraEn());
        } catch (RequestNotPermitted e) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos de login. Probá de nuevo en un minuto.");
        }
    }
}
