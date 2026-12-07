package com.museo.shanghai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "exposicion_imagenes")
public class ImagenExposicion {
    @Id
    @Column(name = "exposicion_id")
    public Long exposicionId;

    @Column(name = "imagen_datos", nullable = false, columnDefinition = "bytea")
    public byte[] datos;

    @Column(name = "imagen_nombre", nullable = false, length = 255)
    public String nombre;

    @Column(name = "imagen_tipo", nullable = false, length = 100)
    public String tipo;
}
