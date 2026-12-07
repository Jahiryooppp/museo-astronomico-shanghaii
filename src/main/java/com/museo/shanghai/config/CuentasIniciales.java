package com.museo.shanghai.config;

import com.museo.shanghai.entity.CodigoRol;
import com.museo.shanghai.service.Cuentas;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;

@Configuration
public class CuentasIniciales {
    @Bean
    ApplicationRunner inicializar(Cuentas cuentas, Environment entorno) {
        return argumentos -> {
            cuentas.inicializar("Administración del museo", entorno.getProperty("MUSEO_ADMIN_EMAIL", ""),
                    entorno.getProperty("MUSEO_ADMIN_PASSWORD", ""), CodigoRol.ADMINISTRADOR);
            cuentas.inicializar("Equipo de exposiciones", entorno.getProperty("MUSEO_EMPLEADO_EMAIL", ""),
                    entorno.getProperty("MUSEO_EMPLEADO_PASSWORD", ""), CodigoRol.EMPLEADO);
        };
    }
}
