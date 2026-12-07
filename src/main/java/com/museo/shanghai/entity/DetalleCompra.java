package com.museo.shanghai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "detalle_compra")
public class DetalleCompra {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "compra_id")
    public Compra compra;
    @ManyToOne(optional = false)
    @JoinColumn(name = "exposicion_id")
    public Exposicion exposicion;
    public String titulo;
    public int cantidad;
    public BigDecimal precioUnitario;
}
