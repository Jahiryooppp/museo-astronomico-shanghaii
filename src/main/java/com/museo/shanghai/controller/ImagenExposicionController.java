package com.museo.shanghai.controller;

import com.museo.shanghai.service.Catalogo;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class ImagenExposicionController {
    private final Catalogo catalogo;

    public ImagenExposicionController(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/exposiciones/{id}/imagen")
    ResponseEntity<byte[]> publica(@PathVariable long id) {
        return imagen(id, true);
    }

    @GetMapping("/empleado/exposiciones/{id}/imagen")
    ResponseEntity<byte[]> empleado(@PathVariable long id) {
        return imagen(id, false);
    }

    private ResponseEntity<byte[]> imagen(long id, boolean soloDisponible) {
        var imagen = catalogo.imagen(id, soloDisponible);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagen.tipo))
                .cacheControl(CacheControl.noStore())
                .body(imagen.datos);
    }
}
