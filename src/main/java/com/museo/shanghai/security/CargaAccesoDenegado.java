package com.museo.shanghai.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;

import java.io.IOException;

public class CargaAccesoDenegado implements AccessDeniedHandler {
    private final AccessDeniedHandler habitual = new AccessDeniedHandlerImpl();
    private final StandardServletMultipartResolver multipart = new StandardServletMultipartResolver();

    @Override
    public void handle(HttpServletRequest solicitud, HttpServletResponse respuesta, AccessDeniedException error)
            throws IOException, ServletException {
        String ruta = solicitud.getServletPath();
        var identidad = SecurityContextHolder.getContext().getAuthentication();
        if (error instanceof CsrfException && "POST".equals(solicitud.getMethod())
                && ruta.matches("/empleado/exposiciones/(nueva|[0-9]+/editar)") && multipart.isMultipart(solicitud)
                && identidad != null && identidad.isAuthenticated()
                && identidad.getAuthorities().stream().anyMatch(rol -> rol.getAuthority().equals("ROLE_EMPLEADO"))) {
            // Tomcat no puede leer el campo CSRF si rechazó el tamaño del formulario.
            try {
                multipart.resolveMultipart(solicitud);
            } catch (MaxUploadSizeExceededException exceso) {
                respuesta.sendRedirect(solicitud.getContextPath() + ruta + "?imagenGrande");
                return;
            } catch (MultipartException malformado) {
                habitual.handle(solicitud, respuesta, error);
                return;
            }
        }
        habitual.handle(solicitud, respuesta, error);
    }
}
