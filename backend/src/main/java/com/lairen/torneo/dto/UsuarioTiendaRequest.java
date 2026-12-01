package com.lairen.torneo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Alta de un usuario de tienda.
 *
 * @param username letras, números, punto, guion o guion bajo (3 a 50)
 * @param password al menos 8 caracteres
 * @param tiendaId la tienda que va a manejar
 */
public record UsuarioTiendaRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{3,50}",
                message = "entre 3 y 50 letras, números, punto, guion o guion bajo") String username,
        @NotBlank @Size(min = 8, max = 72, message = "entre 8 y 72 caracteres") String password,
        @NotNull Long tiendaId) {
}
