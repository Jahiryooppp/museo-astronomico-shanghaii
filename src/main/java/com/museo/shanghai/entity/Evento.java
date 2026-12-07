package com.museo.shanghai.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "bitacora")
public class Evento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String responsable;
    public String accion;
    public Instant fecha = Instant.now();
    public String ip;
    public String entidad;
    public Long identificador;
    public String descripcion;
}
