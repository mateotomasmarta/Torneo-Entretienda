package com.lairen.torneo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Los máximos son holgados (los usuarios tienen hasta 50 caracteres y las claves hasta 72): solo evitan textos enormes. */
public record LoginRequest(@NotBlank @Size(max = 100) String username, @NotBlank @Size(max = 200) String password) {
}
