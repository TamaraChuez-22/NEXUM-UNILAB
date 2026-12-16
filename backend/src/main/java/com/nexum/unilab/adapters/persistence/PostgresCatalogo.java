package com.nexum.unilab.adapters.persistence;

import com.nexum.unilab.adapters.persistence.entity.UnidadEntity;
import com.nexum.unilab.adapters.persistence.repository.UnidadJpaRepository;
import com.nexum.unilab.domain.model.UnidadEquipo;
import com.nexum.unilab.domain.port.CatalogoRepository;
import com.nexum.unilab.domain.port.UnidadEquipoRepository;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Reemplaza a MemoriaCatalogo cuando nexum.persistencia=postgres. */
@Component
@ConditionalOnProperty(name = "nexum.persistencia", havingValue = "postgres")
@Transactional(readOnly = true)
public class PostgresCatalogo implements CatalogoRepository, UnidadEquipoRepository {

    private final UnidadJpaRepository repositorio;

    public PostgresCatalogo(UnidadJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    @Transactional
    public UnidadEquipo guardar(UnidadEquipo u) {
        UnidadEntity entidad;
        if (u.id() == null) {
            entidad = new UnidadEntity(u.codigo(), u.nombre(), u.descripcion(), u.estado());
        } else {
            entidad = repositorio.findById(u.id())
                    .orElseThrow(() -> new NoSuchElementException("La unidad no existe"));
            entidad.actualizar(u.nombre(), u.descripcion(), u.estado());
        }
        try {
            return MapeadorPersistencia.aDominio(repositorio.saveAndFlush(entidad));
        } catch (DataIntegrityViolationException e) {
            // p. ej. dos laboratoristas crean el mismo código a la vez
            throw new IllegalStateException("Ya existe una unidad con ese codigo", e);
        }
    }

    @Override
    public Optional<UnidadEquipo> buscarPorId(Long id) {
        return repositorio.findById(id).map(MapeadorPersistencia::aDominio);
    }

    @Override
    public boolean existeCodigo(String codigo) {
        return repositorio.existsByCodigo(codigo);
    }

    @Override
    public List<UnidadEquipo> listar() {
        return repositorio.findAllByOrderByIdAsc().stream().map(MapeadorPersistencia::aDominio).toList();
    }
}
