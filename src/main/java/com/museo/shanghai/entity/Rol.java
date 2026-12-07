package com.museo.shanghai.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "roles")
public class Rol {
    @Id
    @Enumerated(EnumType.STRING)
    public CodigoRol codigo;
}
