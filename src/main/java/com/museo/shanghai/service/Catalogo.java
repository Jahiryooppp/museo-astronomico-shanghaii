package com.museo.shanghai.service;

import com.museo.shanghai.dto.FormExposicion;
import com.museo.shanghai.entity.Exposicion;
import com.museo.shanghai.entity.ImagenExposicion;
import com.museo.shanghai.exception.OperacionInvalida;
import org.springframework.web.multipart.MultipartFile;
import com.museo.shanghai.exception.NoEncontrado;
import com.museo.shanghai.repository.Exposiciones;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class Catalogo {
    private final Exposiciones exposiciones;
    private final Bitacora bitacora;

    private final ImagenesCatalogo imagenes;

    public Catalogo(Exposiciones exposiciones, Bitacora bitacora, ImagenesCatalogo imagenes) {
        this.exposiciones = exposiciones;
        this.bitacora = bitacora;
        this.imagenes = imagenes;
    }

    public Page<Exposicion> buscar(String texto, String categoria, Boolean disponible, int pagina, int tamanio) {
        Specification<Exposicion> filtros = (raiz, consulta, cb) -> cb.isFalse(raiz.get("eliminada"));
        if (!texto.isBlank()) {
            filtros = filtros.and((raiz, consulta, cb) -> cb.gt(cb.locate(cb.lower(raiz.get("nombre")),
                    texto.strip().toLowerCase(Locale.ROOT)), 0));
        }
        if (!categoria.isBlank()) {
            filtros = filtros.and((raiz, consulta, cb) -> cb.gt(cb.locate(cb.lower(raiz.get("categoria")),
                    categoria.strip().toLowerCase(Locale.ROOT)), 0));
        }
        if (disponible != null) {
            filtros = filtros.and((raiz, consulta, cb) -> cb.equal(raiz.get("disponible"), disponible));
        }
        return exposiciones.findAll(filtros, PageRequest.of(Math.max(0, pagina), tamanio,
                Sort.by("fecha", "id")));
    }

    public Exposicion detalle(long id, boolean soloDisponible) {
        return exposiciones.findByIdAndEliminadaFalse(id)
                .filter(e -> !soloDisponible || e.disponible).orElseThrow(NoEncontrado::new);
    }

    @Transactional
    public void guardar(Long id, FormExposicion datos, MultipartFile archivo, String actor) {
        boolean seleccionado = archivo != null && (!archivo.isEmpty()
                || (archivo.getOriginalFilename() != null && !archivo.getOriginalFilename().isBlank()));
        if (id == null && !seleccionado) {
            throw new OperacionInvalida("Selecciona una imagen para la exposición.");
        }
        ImagenExposicion imagen = seleccionado ? imagenes.preparar(archivo) : null;
        Exposicion exposicion = id == null ? new Exposicion() : bloquear(id);
        exposicion.nombre = datos.nombre().strip();
        exposicion.descripcion = datos.descripcion().strip();
        exposicion.categoria = datos.categoria().strip();
        exposicion.fecha = datos.fecha();
        exposicion.precio = datos.precio();
        exposicion.disponible = datos.disponible();
        exposiciones.save(exposicion);
        if (imagen != null) {
            imagenes.guardar(exposicion.id, imagen);
        }
        bitacora.registrar(actor, id == null ? "CREAR_EXPOSICION" : "EDITAR_EXPOSICION",
                "exposiciones", exposicion.id, "Catálogo actualizado");
    }

    @Transactional
    public void eliminar(long id, String actor) {
        Exposicion exposicion = bloquear(id);
        exposicion.disponible = false;
        exposicion.eliminada = true;
        bitacora.registrar(actor, "ELIMINAR_EXPOSICION", "exposiciones", id, "Exposición archivada");
    }

    @Transactional(readOnly = true)
    public ImagenExposicion imagen(long id, boolean soloDisponible) {
        return imagenes.consultar(detalle(id, soloDisponible));
    }

    private Exposicion bloquear(long id) {
        return exposiciones.bloquearFila(id).orElseThrow(NoEncontrado::new);
    }
}
