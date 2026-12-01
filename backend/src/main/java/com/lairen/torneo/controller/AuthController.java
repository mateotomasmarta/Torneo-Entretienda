package com.lairen.torneo.controller;

import com.lairen.torneo.dto.LoginRequest;
import com.lairen.torneo.dto.LoginResponse;
import com.lairen.torneo.security.TokenService.Token;
import com.lairen.torneo.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticación")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService auth;

    @Operation(summary = "Login del panel (admin o tienda)",
            description = "Devuelve un JWT y el rol: un admin usa /api/admin/**; un usuario de tienda, /api/tienda/**. "
                    + "401 si el usuario o la contraseña son incorrectos; 429 si hubo demasiados intentos.")
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest pedido) {
        Token token = auth.login(pedido.username(), pedido.password());
        return new LoginResponse(token.valor(), "Bearer", token.expiraEn(), token.rol(),
                token.tiendaId() == null ? null : new LoginResponse.TiendaRef(token.tiendaId(), token.tiendaNombre()));
    }
}
