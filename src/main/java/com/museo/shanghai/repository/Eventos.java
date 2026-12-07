package com.museo.shanghai.repository;

import com.museo.shanghai.entity.Evento;
import org.springframework.data.jpa.repository.*;
import java.util.List;

public interface Eventos extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {
    List<Evento> findTop8ByOrderByFechaDescIdDesc();
}
