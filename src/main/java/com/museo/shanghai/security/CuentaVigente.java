package com.museo.shanghai.security;

import com.museo.shanghai.repository.Usuarios;
import com.museo.shanghai.service.Cuentas;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public class CuentaVigente extends OncePerRequestFilter {
    private final Usuarios usuarios;
    private final Cuentas cuentas;

    public CuentaVigente(Usuarios usuarios, Cuentas cuentas) {
        this.usuarios = usuarios;
        this.cuentas = cuentas;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var identidad = SecurityContextHolder.getContext().getAuthentication();
        if (identidad != null && identidad.isAuthenticated() && identidad.getPrincipal() instanceof Identidad cuenta) {
            boolean vigente = usuarios.findById(cuenta.id())
                    .filter(u -> u.revisionSesion == cuenta.revision() && u.correo.equals(cuenta.getUsername()))
                    .filter(cuentas::habilitado)
                    .filter(u -> identidad.getAuthorities().stream()
                            .anyMatch(a -> a.getAuthority().equals("ROLE_" + u.rol.codigo.name())))
                    .isPresent();
            if (!vigente) {
                new SecurityContextLogoutHandler().logout(request, response, identidad);
                response.sendRedirect(request.getContextPath() + "/login?revocada");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
