package com.museo.shanghai.repository;

import com.museo.shanghai.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface Roles extends JpaRepository<Rol, CodigoRol> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Rol r where r.codigo = :codigo")
    Optional<Rol> bloquearFila(CodigoRol codigo);
}
