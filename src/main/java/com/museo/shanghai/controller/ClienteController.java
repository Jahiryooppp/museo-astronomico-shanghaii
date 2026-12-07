package com.museo.shanghai.controller;

import com.museo.shanghai.dto.*;
import com.museo.shanghai.entity.*;
import com.museo.shanghai.exception.OperacionInvalida;
import com.museo.shanghai.exception.NoEncontrado;
import com.museo.shanghai.repository.Compras;
import com.museo.shanghai.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import java.util.UUID;

@Controller
@RequestMapping("/cliente")
public class ClienteController {
    private static final String RESUMEN = "resumenCompra";
    private final Cuentas cuentas;
    private final Catalogo catalogo;
    private final Entradas entradas;
    private final Compras compras;

    public ClienteController(Cuentas cuentas, Catalogo catalogo, Entradas entradas, Compras compras) {
        this.cuentas = cuentas;
        this.catalogo = catalogo;
        this.entradas = entradas;
        this.compras = compras;
    }

    @GetMapping
    String inicio(Principal sesion, Model modelo) {
        modelo.addAttribute("usuario", cuentas.porCorreo(sesion.getName()));
        modelo.addAttribute("destacadas", catalogo.buscar("", "", true, 0, 3).getContent());
        return "cliente/dashboard";
    }

    @GetMapping("/perfil")
    String perfil(Principal sesion, Model modelo) {
        modelo.addAttribute("usuario", cuentas.porCorreo(sesion.getName()));
        return "cliente/perfil";
    }

    @GetMapping("/comprar/{id}")
    String comprar(@PathVariable long id, Model modelo) {
        modelo.addAttribute("cantidad", new Cantidad(1));
        modelo.addAttribute("exposicion", catalogo.detalle(id, true));
        return "cliente/comprar";
    }

    @PostMapping("/comprar/{id}/resumen")
    String resumen(@PathVariable long id, @Valid @ModelAttribute("cantidad") Cantidad cantidad,
                   BindingResult errores, HttpSession sesion, Model modelo) {
        Exposicion exposicion = catalogo.detalle(id, true);
        if (errores.hasErrors()) {
            modelo.addAttribute("exposicion", exposicion);
            return "cliente/comprar";
        }
        sesion.setAttribute(RESUMEN, new ResumenCompra(UUID.randomUUID(), id, exposicion.nombre,
                cantidad.cantidad(), exposicion.precio));
        return "redirect:/cliente/confirmar";
    }

    @GetMapping("/confirmar")
    String confirmar(HttpSession sesion, Principal usuario, Model modelo, RedirectAttributes aviso) {
        if (!(sesion.getAttribute(RESUMEN) instanceof ResumenCompra resumen)) {
            aviso.addFlashAttribute("error", "Selecciona una exposición y la cantidad de entradas.");
            return "redirect:/exposiciones";
        }
        var confirmada = entradas.confirmada(resumen.referencia(), usuario.getName());
        if (confirmada.isPresent()) {
            return "redirect:/cliente/historial/" + confirmada.get().id;
        }
        modelo.addAttribute("resumen", resumen);
        return "cliente/comprar";
    }

    @PostMapping("/confirmar")
    String confirmar(@RequestParam UUID referencia, HttpSession sesion, Principal usuario, RedirectAttributes aviso) {
        if (!(sesion.getAttribute(RESUMEN) instanceof ResumenCompra resumen)
                || !resumen.referencia().equals(referencia)) {
            var confirmada = entradas.confirmada(referencia, usuario.getName());
            if (confirmada.isPresent()) {
                return "redirect:/cliente/historial/" + confirmada.get().id;
            }
            aviso.addFlashAttribute("error", "El resumen dejó de estar vigente. Selecciona tus entradas otra vez.");
            return "redirect:/exposiciones";
        }
        try {
            long id = entradas.confirmar(resumen, usuario.getName());
            aviso.addFlashAttribute("exito", "Compra simulada confirmada.");
            return "redirect:/cliente/historial/" + id;
        } catch (NoEncontrado error) {
            aviso.addFlashAttribute("error", "La exposición ya no está disponible.");
            return "redirect:/exposiciones";
        } catch (OperacionInvalida error) {
            aviso.addFlashAttribute("error", error.getMessage());
            return "redirect:/exposiciones";
        }
    }

    @GetMapping("/historial")
    String historial(Principal sesion, @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        long id = cuentas.porCorreo(sesion.getName()).id;
        modelo.addAttribute("resultados", compras.findByUsuarioId(id, Consultas.pagina(pagina, "fecha")));
        return "cliente/historial";
    }

    @GetMapping("/historial/{id}")
    String detalle(@PathVariable long id, Principal sesion, Model modelo) {
        Compra compra = entradas.consultar(id, sesion.getName());
        modelo.addAttribute("compra", compra);
        modelo.addAttribute("detalles", entradas.detalles(compra));
        return "cliente/historial";
    }

    @GetMapping("/cambiar-password")
    String password(Model modelo) {
        modelo.addAttribute("cambioPassword", new CambioPassword("", "", ""));
        return "cliente/cambiar-password";
    }

    @PostMapping("/cambiar-password")
    String password(@Valid @ModelAttribute CambioPassword cambioPassword, BindingResult errores,
                    Principal sesion, HttpSession http, RedirectAttributes aviso) {
        if (errores.hasErrors()) {
            return "cliente/cambiar-password";
        }
        try {
            cuentas.cambiarPassword(sesion.getName(), cambioPassword);
        } catch (OperacionInvalida error) {
            errores.reject("password", error.getMessage());
            return "cliente/cambiar-password";
        }
        http.invalidate();
        aviso.addFlashAttribute("exito", "Contraseña actualizada. Ingresa con tu nueva contraseña.");
        return "redirect:/login";
    }
}
