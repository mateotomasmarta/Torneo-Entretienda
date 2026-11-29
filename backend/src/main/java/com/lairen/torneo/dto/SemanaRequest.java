package com.lairen.torneo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SemanaRequest(@NotNull @Positive Integer numero) {
}
