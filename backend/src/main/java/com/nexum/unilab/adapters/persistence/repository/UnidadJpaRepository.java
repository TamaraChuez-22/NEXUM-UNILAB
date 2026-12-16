package com.nexum.unilab.adapters.persistence.repository;

import com.nexum.unilab.adapters.persistence.entity.UnidadEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnidadJpaRepository extends JpaRepository<UnidadEntity, Long> {

    boolean existsByCodigo(String codigo);

    List<UnidadEntity> findAllByOrderByIdAsc();
}
