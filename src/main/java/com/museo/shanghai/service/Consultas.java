package com.museo.shanghai.service;

import com.museo.shanghai.entity.*;
import com.museo.shanghai.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.Locale;

@Service
public class Consultas {
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    private final Usuarios usuarios;
    private final Eventos eventos;
    private final Compras compras;

    public Consultas(Usuarios usuarios, Eventos eventos, Compras compras) {
        this.usuarios = usuarios;
        this.eventos = eventos;
        this.compras = compras;
    }

    public static Pageable pagina(int numero, String campo) {
        return PageRequest.of(Math.max(0, numero), 15, Sort.by(Sort.Direction.DESC, campo, "id"));
    }

    public Page<Usuario> usuarios(String texto, Boolean bloqueado, EstadoAprobacion estado, int pagina) {
        Specification<Usuario> filtros = Specification.unrestricted();
        if (!texto.isBlank()) {
            String termino = texto.strip().toLowerCase(Locale.ROOT);
            filtros = filtros.and((r, q, cb) -> cb.or(cb.gt(cb.locate(cb.lower(r.get("nombre")), termino), 0),
                    cb.gt(cb.locate(r.get("correo"), termino), 0)));
        }
        if (bloqueado != null) {
            filtros = filtros.and((r, q, cb) -> cb.equal(r.get("bloqueado"), bloqueado));
        }
        if (estado != null) {
            filtros = filtros.and((r, q, cb) -> {
                var subconsulta = q.subquery(Long.class);
                var solicitud = subconsulta.from(Aprobacion.class);
                subconsulta.select(solicitud.get("id")).where(cb.equal(solicitud.get("usuario"), r),
                        cb.equal(solicitud.get("estado"), estado));
                return cb.exists(subconsulta);
            });
        }
        return usuarios.findAll(filtros, pagina(pagina, "creado"));
    }

    public Page<Evento> eventos(String usuario, String accion, LocalDate desde, LocalDate hasta, int pagina) {
        Specification<Evento> filtros = fechas(desde, hasta);
        if (!usuario.isBlank()) {
            filtros = filtros.and((r, q, cb) -> cb.gt(cb.locate(r.get("responsable"),
                    usuario.strip().toLowerCase(Locale.ROOT)), 0));
        }
        if (!accion.isBlank()) {
            filtros = filtros.and((r, q, cb) -> cb.equal(r.get("accion"), accion.strip().toUpperCase(Locale.ROOT)));
        }
        return eventos.findAll(filtros, pagina(pagina, "fecha"));
    }

    public Page<Compra> compras(LocalDate desde, LocalDate hasta, int pagina) {
        return compras.findAll(fechas(desde, hasta), pagina(pagina, "fecha"));
    }

    private static <T> Specification<T> fechas(LocalDate desde, LocalDate hasta) {
        Specification<T> filtros = Specification.unrestricted();
        if (desde != null) {
            filtros = filtros.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.<Instant>get("fecha"),
                    desde.atStartOfDay(ZONA).toInstant()));
        }
        if (hasta != null) {
            filtros = filtros.and((r, q, cb) -> cb.lessThan(r.<Instant>get("fecha"),
                    hasta.plusDays(1).atStartOfDay(ZONA).toInstant()));
        }
        return filtros;
    }
}
