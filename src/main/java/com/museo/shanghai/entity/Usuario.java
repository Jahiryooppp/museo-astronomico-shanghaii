package com.museo.shanghai.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String nombre;
    public String correo;
    @Column(name = "password_hash")
    public String passwordHash;
    @ManyToOne(optional = false)
    @JoinColumn(name = "rol")
    public Rol rol;
    public boolean bloqueado;
    public long revisionSesion;
    public Instant creado = Instant.now();
}
