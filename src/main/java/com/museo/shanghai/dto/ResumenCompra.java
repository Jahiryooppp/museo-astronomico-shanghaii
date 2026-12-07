package com.museo.shanghai.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

public record ResumenCompra(UUID referencia, long exposicionId, String titulo, int cantidad, BigDecimal precio)
        implements Serializable {
    public BigDecimal total() {
        return precio.multiply(BigDecimal.valueOf(cantidad));
    }
}
