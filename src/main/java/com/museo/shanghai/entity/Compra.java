package com.museo.shanghai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "compras")
public class Compra {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    public Usuario usuario;
    public UUID referencia;
    public Instant fecha = Instant.now();
    public BigDecimal total;
}
