package com.museo.shanghai.service;

import com.museo.shanghai.dto.ResumenCompra;
import com.museo.shanghai.entity.*;
import com.museo.shanghai.exception.*;
import com.museo.shanghai.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class Entradas {
    private final Compras compras;
    private final Detalles detalles;
    private final Usuarios usuarios;
    private final Exposiciones exposiciones;
    private final Cuentas cuentas;
    private final Bitacora bitacora;

    public Entradas(Compras compras, Detalles detalles, Usuarios usuarios, Exposiciones exposiciones,
                    Cuentas cuentas, Bitacora bitacora) {
        this.compras = compras;
        this.detalles = detalles;
        this.usuarios = usuarios;
        this.exposiciones = exposiciones;
        this.cuentas = cuentas;
        this.bitacora = bitacora;
    }

    @Transactional
    public long confirmar(ResumenCompra resumen, String correo) {
        Usuario cliente = usuarios.bloquearFila(cuentas.porCorreo(correo).id).orElseThrow(NoEncontrado::new);
        if (cliente.rol.codigo != CodigoRol.CLIENTE || !cuentas.habilitado(cliente)) {
            throw new org.springframework.security.access.AccessDeniedException("Acceso restringido");
        }
        var existente = compras.findByReferenciaAndUsuarioId(resumen.referencia(), cliente.id);
        if (existente.isPresent()) {
            return existente.get().id;
        }
        Exposicion exposicion = exposiciones.bloquearFila(resumen.exposicionId()).orElseThrow(NoEncontrado::new);
        if (!exposicion.disponible || exposicion.precio.compareTo(resumen.precio()) != 0
                || !exposicion.nombre.equals(resumen.titulo())) {
            throw new OperacionInvalida("La exposición cambió. Revisa el catálogo y genera otro resumen.");
        }
        if (resumen.cantidad() < 1 || resumen.cantidad() > 20) {
            throw new OperacionInvalida("Selecciona entre 1 y 20 entradas.");
        }

        Compra compra = new Compra();
        compra.usuario = cliente;
        compra.referencia = resumen.referencia();
        compra.total = exposicion.precio.multiply(BigDecimal.valueOf(resumen.cantidad()));
        compras.save(compra);

        DetalleCompra detalle = new DetalleCompra();
        detalle.compra = compra;
        detalle.exposicion = exposicion;
        detalle.titulo = exposicion.nombre;
        detalle.cantidad = resumen.cantidad();
        detalle.precioUnitario = exposicion.precio;
        detalles.save(detalle);
        bitacora.registrar(correo, "COMPRA", "compras", compra.id, "Compra simulada confirmada");
        return compra.id;
    }

    public Compra consultar(long id, String correo) {
        return compras.findByIdAndUsuarioId(id, cuentas.porCorreo(correo).id).orElseThrow(NoEncontrado::new);
    }

    public Optional<Compra> confirmada(UUID referencia, String correo) {
        return compras.findByReferenciaAndUsuarioId(referencia, cuentas.porCorreo(correo).id);
    }

    public Compra consultarParaEmpleado(long id) {
        return compras.findById(id).orElseThrow(NoEncontrado::new);
    }

    public List<DetalleCompra> detalles(Compra compra) {
        return detalles.findByCompraId(compra.id);
    }
}
