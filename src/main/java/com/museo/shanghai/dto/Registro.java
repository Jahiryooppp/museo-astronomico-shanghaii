package com.museo.shanghai.dto;

import jakarta.validation.constraints.*;

public record Registro(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Email @Size(max = 254) String correo,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 72) String confirmacion) {
}
