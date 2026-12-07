package com.museo.shanghai.controller;

import com.museo.shanghai.dto.Registro;
import com.museo.shanghai.exception.OperacionInvalida;
import com.museo.shanghai.service.*;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PublicoController {
    private final Catalogo catalogo;
    private final Cuentas cuentas;

    public PublicoController(Catalogo catalogo, Cuentas cuentas) {
        this.catalogo = catalogo;
        this.cuentas = cuentas;
    }

    @GetMapping("/")
    String inicio(Model modelo) {
        modelo.addAttribute("destacadas", catalogo.buscar("", "", true, 0, 3).getContent());
        return "index";
    }

    @GetMapping("/museo")
    String museo() {
        return "museo";
    }

    @GetMapping("/exposiciones")
    String exposiciones(@RequestParam(defaultValue = "") String q,
                        @RequestParam(defaultValue = "") String categoria,
                        @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        modelo.addAttribute("resultados", catalogo.buscar(q, categoria, true, pagina, 9));
        modelo.addAttribute("q", q);
        modelo.addAttribute("categoria", categoria);
        return "exposiciones";
    }

    @GetMapping("/exposiciones/{id}")
    String detalle(@PathVariable long id, Model modelo) {
        modelo.addAttribute("exposicion", catalogo.detalle(id, true));
        modelo.addAttribute("vistaEmpleado", false);
        return "detalle-exposicion";
    }

    @GetMapping("/login")
    String login(Authentication sesion) {
        return sesion == null || sesion instanceof AnonymousAuthenticationToken ? "login" : "redirect:/panel";
    }

    @GetMapping("/registro")
    String registro(Model modelo) {
        modelo.addAttribute("registro", new Registro("", "", "", ""));
        return "registro";
    }

    @PostMapping("/registro")
    String registrar(@Valid @ModelAttribute Registro registro, BindingResult errores, RedirectAttributes aviso) {
        if (errores.hasErrors()) {
            return "registro";
        }
        try {
            cuentas.registrar(registro);
        } catch (OperacionInvalida error) {
            errores.reject("registro", error.getMessage());
            return "registro";
        } catch (DataIntegrityViolationException error) {
            errores.rejectValue("correo", "duplicado", "El correo ya está registrado.");
            return "registro";
        }
        aviso.addFlashAttribute("exito", "Solicitud enviada. Podrás ingresar cuando administración apruebe tu cuenta.");
        return "redirect:/login";
    }

    @GetMapping("/panel")
    String panel(Authentication sesion) {
        return switch (cuentas.porCorreo(sesion.getName()).rol.codigo) {
            case ADMINISTRADOR -> "redirect:/admin";
            case EMPLEADO -> "redirect:/empleado";
            case CLIENTE -> "redirect:/cliente";
        };
    }
}
