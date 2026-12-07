package com.museo.shanghai.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "aprobaciones")
public class Aprobacion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @OneToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    public Usuario usuario;
    @Enumerated(EnumType.STRING)
    public EstadoAprobacion estado = EstadoAprobacion.PENDIENTE;
    @ManyToOne
    @JoinColumn(name = "responsable_id")
    public Usuario responsable;
    public Instant solicitado = Instant.now();
    public Instant decidido;
}
