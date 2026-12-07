package com.museo.shanghai.controller;

import com.museo.shanghai.dto.FormExposicion;
import com.museo.shanghai.entity.Compra;
import com.museo.shanghai.entity.Exposicion;
import com.museo.shanghai.exception.OperacionInvalida;
import com.museo.shanghai.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;
import java.security.Principal;
import java.time.LocalDate;

@Controller
@RequestMapping("/empleado")
public class EmpleadoController {
    private final Catalogo catalogo;
    private final Consultas consultas;

    private final Entradas entradas;

    public EmpleadoController(Catalogo catalogo, Consultas consultas, Entradas entradas) {
        this.catalogo = catalogo;
        this.consultas = consultas;
        this.entradas = entradas;
    }

    @GetMapping
    String inicio(Model modelo) {
        modelo.addAttribute("exposiciones", catalogo.buscar("", "", null, 0, 1).getTotalElements());
        modelo.addAttribute("activas", catalogo.buscar("", "", true, 0, 1).getTotalElements());
        modelo.addAttribute("compras", consultas.compras(null, null, 0).getTotalElements());
        return "empleado/dashboard";
    }

    @GetMapping("/exposiciones")
    String lista(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String categoria,
                 @RequestParam(required = false) Boolean disponible, @RequestParam(defaultValue = "0") int pagina,
                 Model modelo) {
        modelo.addAttribute("resultados", catalogo.buscar(q, categoria, disponible, pagina, 15));
        modelo.addAttribute("q", q);
        modelo.addAttribute("categoria", categoria);
        modelo.addAttribute("disponible", disponible);
        return "empleado/exposiciones";
    }

    @GetMapping("/exposiciones/{id}")
    String detalle(@PathVariable long id, Model modelo) {
        modelo.addAttribute("exposicion", catalogo.detalle(id, false));
        modelo.addAttribute("vistaEmpleado", true);
        return "detalle-exposicion";
    }

    @GetMapping("/exposiciones/nueva")
    String crear(Model modelo) {
        modelo.addAttribute("formExposicion", new FormExposicion("", "", "", null, null, true));
        modelo.addAttribute("id", null);
        return "empleado/exposicion-form";
    }

    @GetMapping("/exposiciones/{id}/editar")
    String editar(@PathVariable long id, Model modelo) {
        Exposicion e = catalogo.detalle(id, false);
        modelo.addAttribute("formExposicion", new FormExposicion(e.nombre, e.descripcion, e.categoria, e.fecha,
                e.precio, e.disponible));
        modelo.addAttribute("id", id);
        return "empleado/exposicion-form";
    }

    @PostMapping({"/exposiciones/nueva", "/exposiciones/{id}/editar"})
    String guardar(@PathVariable(required = false) Long id, @Valid @ModelAttribute FormExposicion formExposicion,
                   BindingResult errores, @RequestParam(required = false) MultipartFile imagenArchivo,
                   Principal sesion, Model modelo, RedirectAttributes aviso) {
        modelo.addAttribute("id", id);
        if (errores.hasErrors()) {
            return "empleado/exposicion-form";
        }
        try {
            catalogo.guardar(id, formExposicion, imagenArchivo, sesion.getName());
        } catch (OperacionInvalida error) {
            errores.reject("imagenArchivo", error.getMessage());
            return "empleado/exposicion-form";
        }
        aviso.addFlashAttribute("exito", "Exposición guardada.");
        return "redirect:/empleado/exposiciones";
    }

    @PostMapping("/exposiciones/{id}/eliminar")
    String eliminar(@PathVariable long id, Principal sesion, RedirectAttributes aviso) {
        catalogo.eliminar(id, sesion.getName());
        aviso.addFlashAttribute("exito", "Exposición archivada.");
        return "redirect:/empleado/exposiciones";
    }

    @GetMapping("/compras")
    String compras(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                   @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        modelo.addAttribute("resultados", consultas.compras(desde, hasta, pagina));
        modelo.addAttribute("desde", desde);
        modelo.addAttribute("hasta", hasta);
        return "empleado/compras";
    }

    @GetMapping("/compras/{id}")
    String detalleCompra(@PathVariable long id, Model modelo) {
        Compra compra = entradas.consultarParaEmpleado(id);
        modelo.addAttribute("compra", compra);
        modelo.addAttribute("detalles", entradas.detalles(compra));
        return "empleado/compras";
    }
}
