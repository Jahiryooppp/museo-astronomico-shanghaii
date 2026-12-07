BEGIN;

-- La restricción anterior de valores permitidos puede seguir activa:
-- PostgreSQL admite NULL en un CHECK de pertenencia.
ALTER TABLE exposiciones ALTER COLUMN imagen DROP NOT NULL;

CREATE TABLE IF NOT EXISTS exposicion_imagenes (
    exposicion_id bigint PRIMARY KEY REFERENCES exposiciones(id),
    imagen_datos bytea NOT NULL CHECK (octet_length(imagen_datos) BETWEEN 1 AND 5242880),
    imagen_nombre varchar(255) NOT NULL CHECK (btrim(imagen_nombre) <> ''),
    imagen_tipo varchar(100) NOT NULL CHECK (imagen_tipo IN ('image/jpeg', 'image/png', 'image/webp'))
);

COMMIT;
