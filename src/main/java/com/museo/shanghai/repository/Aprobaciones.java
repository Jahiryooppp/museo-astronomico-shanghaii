package com.museo.shanghai.repository;

import com.museo.shanghai.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface Aprobaciones extends JpaRepository<Aprobacion, Long> {
    Optional<Aprobacion> findByUsuarioId(long id);
    List<Aprobacion> findByUsuarioIdIn(Collection<Long> ids);
    Page<Aprobacion> findByEstado(EstadoAprobacion estado, Pageable pagina);
}
