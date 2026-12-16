package com.nexum.unilab.adapters.persistence.repository;

import com.nexum.unilab.adapters.persistence.entity.CambioEstadoEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CambioEstadoJpaRepository extends JpaRepository<CambioEstadoEntity, Long> {

    @Query("select c from CambioEstadoEntity c where c.solicitud.id = :solicitudId order by c.id")
    List<CambioEstadoEntity> listarPorSolicitud(@Param("solicitudId") Long solicitudId);
}
