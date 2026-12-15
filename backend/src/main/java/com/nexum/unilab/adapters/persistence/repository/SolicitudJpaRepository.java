package com.nexum.unilab.adapters.persistence.repository;

import com.nexum.unilab.adapters.persistence.entity.SolicitudEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudJpaRepository extends JpaRepository<SolicitudEntity, Long> {

    @Query("select s from SolicitudEntity s where s.unidad.id = :unidadId order by s.id")
    List<SolicitudEntity> listarPorUnidad(@Param("unidadId") Long unidadId);

    @Query("select s from SolicitudEntity s where s.solicitante.id = :solicitanteId order by s.id")
    List<SolicitudEntity> listarPorSolicitante(@Param("solicitanteId") Long solicitanteId);
}
