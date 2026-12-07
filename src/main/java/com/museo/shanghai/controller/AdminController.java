package com.museo.shanghai.controller;

import com.museo.shanghai.dto.FormUsuario;
import com.museo.shanghai.entity.*;
import com.museo.shanghai.exception.*;
import com.museo.shanghai.repository.*;
import com.museo.shanghai.service.*;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import java.time.LocalDate;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final Usuarios usuarios;
    private final Compras compras;
    private final Eventos eventos;
    private final Aprobaciones aprobaciones;
    private final Cuentas cuentas;
    private final Consultas consultas;

    public AdminController(Usuarios usuarios, Compras compras, Eventos eventos, Aprobaciones aprobaciones,
                           Cuentas cuentas, Consultas consultas) {
        this.usuarios = usuarios;
        this.compras = compras;
        this.eventos = eventos;
        this.aprobaciones = aprobaciones;
        this.cuentas = cuentas;
        this.consultas = consultas;
    }

    @GetMapping
    String inicio(Model modelo) {
        modelo.addAttribute("usuarios", usuarios.count());
        modelo.addAttribute("clientes", usuarios.countByRolCodigo(CodigoRol.CLIENTE));
        modelo.addAttribute("empleados", usuarios.countByRolCodigo(CodigoRol.EMPLEADO));
        modelo.addAttribute("compras", compras.count());
        modelo.addAttribute("eventos", eventos.findTop8ByOrderByFechaDescIdDesc());
        return "admin/dashboard";
    }

    @GetMapping("/usuarios")
    String usuarios(@RequestParam(defaultValue = "") String q, @RequestParam(required = false) Boolean bloqueado,
                    @RequestParam(required = false) EstadoAprobacion estado,
                    @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        var resultados = consultas.usuarios(q, bloqueado, estado, pagina);
        var solicitudes = aprobaciones.findByUsuarioIdIn(resultados.map(u -> u.id).getContent());
        modelo.addAttribute("solicitudes", solicitudes.stream()
                .collect(Collectors.toMap(a -> a.usuario.id, a -> a.estado)));
        modelo.addAttribute("resultados", resultados);
        modelo.addAttribute("estado", estado);
        modelo.addAttribute("estados", EstadoAprobacion.values());
        modelo.addAttribute("q", q);
        modelo.addAttribute("bloqueado", bloqueado);
        return "admin/usuarios";
    }

    @GetMapping("/usuarios/nuevo")
    String nuevo(Model modelo) {
        modelo.addAttribute("formUsuario", new FormUsuario("", "", CodigoRol.CLIENTE, ""));
        return formulario(null, modelo);
    }

    @GetMapping("/usuarios/{id}/editar")
    String editar(@PathVariable long id, Model modelo) {
        Usuario usuario = usuarios.findById(id).orElseThrow(NoEncontrado::new);
        modelo.addAttribute("formUsuario", new FormUsuario(usuario.nombre, usuario.correo, usuario.rol.codigo, ""));
        return formulario(id, modelo);
    }

    @PostMapping({"/usuarios/nuevo", "/usuarios/{id}/editar"})
    String guardar(@PathVariable(required = false) Long id, @Valid @ModelAttribute FormUsuario formUsuario,
                   BindingResult errores, Principal sesion, Model modelo, RedirectAttributes aviso) {
        if (!errores.hasErrors()) {
            try {
                if (id == null) {
                    cuentas.crearUsuario(formUsuario, sesion.getName());
                } else {
                    cuentas.editar(id, formUsuario, sesion.getName());
                }
                aviso.addFlashAttribute("exito", "Cuenta guardada.");
                return "redirect:/admin/usuarios";
            } catch (OperacionInvalida error) {
                errores.reject("usuario", error.getMessage());
            } catch (DataIntegrityViolationException error) {
                errores.rejectValue("correo", "duplicado", "El correo ya está registrado.");
            }
        }
        return formulario(id, modelo);
    }

    @PostMapping("/usuarios/{id}/estado")
    String estado(@PathVariable long id, @RequestParam boolean bloquear, Principal sesion, RedirectAttributes aviso) {
        try {
            cuentas.estado(id, bloquear, sesion.getName());
            aviso.addFlashAttribute("exito", "Estado de la cuenta actualizado.");
        } catch (OperacionInvalida error) {
            aviso.addFlashAttribute("error", error.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/aprobaciones")
    String solicitudes(@RequestParam(defaultValue = "PENDIENTE") EstadoAprobacion estado,
                       @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        modelo.addAttribute("resultados", aprobaciones.findByEstado(estado, Consultas.pagina(pagina, "solicitado")));
        modelo.addAttribute("estado", estado);
        modelo.addAttribute("estados", EstadoAprobacion.values());
        return "admin/aprobaciones";
    }

    @PostMapping("/aprobaciones/{id}")
    String decidir(@PathVariable long id, @RequestParam EstadoAprobacion decision, Principal sesion,
                   RedirectAttributes aviso) {
        try {
            cuentas.decidir(id, decision, sesion.getName());
            aviso.addFlashAttribute("exito", "Solicitud resuelta.");
        } catch (OperacionInvalida error) {
            aviso.addFlashAttribute("error", error.getMessage());
        }
        return "redirect:/admin/aprobaciones";
    }

    @GetMapping("/bitacora")
    String bitacora(@RequestParam(defaultValue = "") String usuario, @RequestParam(defaultValue = "") String accion,
                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                   @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        modelo.addAttribute("resultados", consultas.eventos(usuario, accion, desde, hasta, pagina));
        modelo.addAttribute("usuarioFiltro", usuario);
        modelo.addAttribute("accion", accion);
        modelo.addAttribute("desde", desde);
        modelo.addAttribute("hasta", hasta);
        return "admin/bitacora";
    }

    private String formulario(Long id, Model modelo) {
        modelo.addAttribute("id", id);
        modelo.addAttribute("roles", CodigoRol.values());
        return "admin/usuario-form";
    }
}
