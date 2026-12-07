package com.museo.shanghai.config;

import jakarta.servlet.SessionTrackingMode;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import java.util.Set;

@Configuration
public class Sesiones {
    @Bean
    ServletContextInitializer configurarSesion(Environment entorno) {
        return contexto -> {
            var cookie = contexto.getSessionCookieConfig();
            cookie.setHttpOnly(true);
            cookie.setSecure(entorno.getProperty("server.servlet.session.cookie.secure", Boolean.class, false));
            contexto.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
            contexto.setSessionTimeout(30);
        };
    }
}
