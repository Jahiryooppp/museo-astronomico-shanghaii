package com.museo.shanghai.dto;

import com.museo.shanghai.entity.CodigoRol;
import jakarta.validation.constraints.*;

public record FormUsuario(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Email @Size(max = 254) String correo,
        @NotNull CodigoRol rol,
        @Size(max = 72) String password) {
}
