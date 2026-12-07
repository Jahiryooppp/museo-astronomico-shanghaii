package com.museo.shanghai.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

public record FormExposicion(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Size(max = 2500) String descripcion,
        @NotBlank @Size(max = 60) String categoria,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
        @NotBlank @Pattern(regexp = "cosmos|luna|tierra|ton618") String imagen,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal precio,
        boolean disponible) {
}
