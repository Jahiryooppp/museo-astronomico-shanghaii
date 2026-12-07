package com.museo.shanghai.service;

import com.museo.shanghai.dto.*;
import com.museo.shanghai.entity.*;
import com.museo.shanghai.exception.*;
import com.museo.shanghai.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@Service
public class Cuentas {
    private final Usuarios usuarios;
    private final Roles roles;
    private final Aprobaciones aprobaciones;
    private final PasswordEncoder encoder;
    private final Bitacora bitacora;

    public Cuentas(Usuarios usuarios, Roles roles, Aprobaciones aprobaciones, PasswordEncoder encoder,
                   Bitacora bitacora) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.aprobaciones = aprobaciones;
        this.encoder = encoder;
        this.bitacora = bitacora;
    }

    public static String normalizar(String correo) {
        return correo.strip().toLowerCase(Locale.ROOT);
    }

    public Usuario porCorreo(String correo) {
        return usuarios.findByCorreo(normalizar(correo)).orElseThrow(NoEncontrado::new);
    }

    public boolean habilitado(Usuario usuario) {
        return !usuario.bloqueado && aprobaciones.findByUsuarioId(usuario.id)
                .map(a -> a.estado == EstadoAprobacion.APROBADO).orElse(true);
    }

    @Transactional
    public void registrar(Registro datos) {
        if (!datos.password().equals(datos.confirmacion())) {
            throw new OperacionInvalida("Las contraseñas deben coincidir.");
        }
        Usuario usuario = crear(datos.nombre(), datos.correo(), datos.password(), CodigoRol.CLIENTE);
        Aprobacion solicitud = new Aprobacion();
        solicitud.usuario = usuario;
        aprobaciones.save(solicitud);
        bitacora.registrar(usuario.correo, "REGISTRO", "usuarios", usuario.id, "Solicitud de acceso recibida");
    }

    @Transactional
    public void crearUsuario(FormUsuario datos, String actor) {
        Usuario usuario = crear(datos.nombre(), datos.correo(), datos.password(), datos.rol());
        bitacora.registrar(actor, "CREAR_USUARIO", "usuarios", usuario.id, "Cuenta creada por administración");
    }

    @Transactional
    public void inicializar(String nombre, String correo, String password, CodigoRol codigo) {
        if (correo.isBlank() && password.isBlank()) {
            return;
        }
        if (!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || correo.length() > 254) {
            throw new IllegalArgumentException("El correo de la cuenta inicial no es válido.");
        }
        roles.bloquearFila(CodigoRol.ADMINISTRADOR).orElseThrow();
        if (!usuarios.existsByCorreo(normalizar(correo))) {
            crearUsuario(new FormUsuario(nombre, correo, codigo, password), "sistema");
        }
    }

    @Transactional
    public void editar(long id, FormUsuario datos, String actor) {
        Usuario usuario = bloquearParaGestion(id, actor);
        if (usuario.correo.equals(actor) && usuario.rol.codigo != datos.rol()) {
            throw new OperacionInvalida("No puedes cambiar el rol de tu propia cuenta.");
        }
        if (usuario.rol.codigo != datos.rol() && aprobaciones.findByUsuarioId(id)
                .filter(a -> a.estado != EstadoAprobacion.APROBADO).isPresent()) {
            throw new OperacionInvalida("Solo puedes cambiar el rol después de aprobar la solicitud.");
        }
        String correo = correoDisponible(datos.correo(), usuario.correo);
        if (!correo.equals(usuario.correo) || usuario.rol.codigo != datos.rol()) {
            usuario.revisionSesion++;
        }
        usuario.nombre = datos.nombre().strip();
        usuario.correo = correo;
        usuario.rol = roles.findById(datos.rol()).orElseThrow();
        bitacora.registrar(actor, "EDITAR_USUARIO", "usuarios", id, "Datos y rol actualizados");
    }

    @Transactional
    public void estado(long id, boolean bloquear, String actor) {
        Usuario usuario = bloquearParaGestion(id, actor);
        if (usuario.correo.equals(actor) && bloquear) {
            throw new OperacionInvalida("No puedes bloquear tu propia cuenta.");
        }
        if (usuario.bloqueado != bloquear) {
            usuario.bloqueado = bloquear;
            usuario.revisionSesion++;
            bitacora.registrar(actor, bloquear ? "BLOQUEO" : "DESBLOQUEO", "usuarios", id,
                    bloquear ? "Cuenta bloqueada" : "Cuenta desbloqueada");
        }
    }

    @Transactional
    public void decidir(long id, EstadoAprobacion decision, String actor) {
        if (decision == EstadoAprobacion.PENDIENTE) {
            throw new OperacionInvalida("Selecciona aprobar o rechazar.");
        }
        bloquearParaGestion(id, actor);
        Aprobacion solicitud = aprobaciones.findByUsuarioId(id).orElseThrow(NoEncontrado::new);
        if (solicitud.estado != EstadoAprobacion.PENDIENTE) {
            throw new OperacionInvalida("Esta solicitud ya fue resuelta.");
        }
        solicitud.estado = decision;
        solicitud.responsable = porCorreo(actor);
        solicitud.decidido = Instant.now();
        bitacora.registrar(actor, decision.name(), "aprobaciones", solicitud.id, "Solicitud revisada");
    }

    @Transactional
    public void cambiarPassword(String correo, CambioPassword datos) {
        Usuario usuario = usuarios.bloquearFila(porCorreo(correo).id).orElseThrow(NoEncontrado::new);
        if (datos.actual().getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(datos.actual(), usuario.passwordHash)) {
            throw new OperacionInvalida("La contraseña actual es incorrecta.");
        }
        if (!datos.nueva().equals(datos.confirmacion())) {
            throw new OperacionInvalida("Las contraseñas deben coincidir.");
        }
        usuario.passwordHash = cifrar(datos.nueva());
        usuario.revisionSesion++;
        bitacora.registrar(correo, "CAMBIO_PASSWORD", "usuarios", usuario.id, "Contraseña actualizada");
    }

    private Usuario bloquearParaGestion(long id, String actor) {
        roles.bloquearFila(CodigoRol.ADMINISTRADOR).orElseThrow();
        Usuario responsable = porCorreo(actor);
        if (responsable.bloqueado || responsable.rol.codigo != CodigoRol.ADMINISTRADOR) {
            throw new org.springframework.security.access.AccessDeniedException("Acceso restringido");
        }
        return usuarios.bloquearFila(id).orElseThrow(NoEncontrado::new);
    }

    private Usuario crear(String nombre, String correo, String password, CodigoRol codigo) {
        Usuario usuario = new Usuario();
        usuario.nombre = nombre.strip();
        usuario.correo = correoDisponible(correo, null);
        usuario.passwordHash = cifrar(password);
        usuario.rol = roles.findById(codigo).orElseThrow();
        return usuarios.saveAndFlush(usuario);
    }

    private String correoDisponible(String correo, String actual) {
        String normalizado = normalizar(correo);
        if (!normalizado.equals(actual) && usuarios.existsByCorreo(normalizado)) {
            throw new OperacionInvalida("El correo ya está registrado.");
        }
        return normalizado;
    }

    private String cifrar(String password) {
        if (password == null || password.isBlank() || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new OperacionInvalida("Usa al menos 8 caracteres y un máximo de 72 bytes para la contraseña.");
        }
        return encoder.encode(password);
    }
}
