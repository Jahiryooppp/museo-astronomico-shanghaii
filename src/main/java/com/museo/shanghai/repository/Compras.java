package com.museo.shanghai.repository;

import com.museo.shanghai.entity.Compra;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
import java.util.UUID;

public interface Compras extends JpaRepository<Compra, Long>, JpaSpecificationExecutor<Compra> {
    Optional<Compra> findByIdAndUsuarioId(long id, long usuario);
    Optional<Compra> findByReferenciaAndUsuarioId(UUID referencia, long usuario);
    Page<Compra> findByUsuarioId(long usuario, Pageable pageable);
}
