package com.museo.shanghai.repository;

import com.museo.shanghai.entity.DetalleCompra;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface Detalles extends JpaRepository<DetalleCompra, Long> {
    List<DetalleCompra> findByCompraId(long compra);
}
