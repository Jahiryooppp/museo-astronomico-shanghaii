package com.museo.shanghai.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class ErroresCarga {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    String archivoGrande(HttpServletRequest solicitud, RedirectAttributes aviso) {
        aviso.addFlashAttribute("error", "La imagen debe pesar como máximo 5 MB. Vuelve a completar el formulario.");
        String ruta = solicitud.getServletPath();
        if (ruta.matches("/empleado/exposiciones/(nueva|[0-9]+/editar)")) {
            return "redirect:" + ruta;
        }
        return "redirect:/empleado/exposiciones";
    }
}
