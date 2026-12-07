package com.museo.shanghai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "exposiciones")
public class Exposicion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String nombre;
    public String descripcion;
    public String categoria;
    public LocalDate fecha;
    public String imagen;
    public BigDecimal precio;
    public boolean disponible;
    public boolean eliminada;
}
