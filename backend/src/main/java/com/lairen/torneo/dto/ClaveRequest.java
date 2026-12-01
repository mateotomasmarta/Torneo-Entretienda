package com.lairen.torneo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contraseña nueva para un usuario de tienda. */
public record ClaveRequest(@NotBlank @Size(min = 8, max = 72, message = "entre 8 y 72 caracteres") String password) {
}
