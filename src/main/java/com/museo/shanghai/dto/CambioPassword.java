package com.museo.shanghai.dto;

import jakarta.validation.constraints.*;

public record CambioPassword(
        @NotBlank @Size(max = 72) String actual,
        @NotBlank @Size(min = 8, max = 72) String nueva,
        @NotBlank @Size(max = 72) String confirmacion) {
}
