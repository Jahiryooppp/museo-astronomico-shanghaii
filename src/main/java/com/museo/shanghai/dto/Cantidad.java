package com.museo.shanghai.dto;

import jakarta.validation.constraints.*;

public record Cantidad(@NotNull @Min(1) @Max(20) Integer cantidad) {
}
