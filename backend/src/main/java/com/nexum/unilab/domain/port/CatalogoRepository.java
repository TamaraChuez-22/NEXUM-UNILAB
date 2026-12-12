package com.nexum.unilab.domain.port;

import com.nexum.unilab.domain.model.UnidadEquipo;
import java.util.List;
import java.util.Optional;

public interface CatalogoRepository {
    UnidadEquipo guardar(UnidadEquipo unidad);
    Optional<UnidadEquipo> buscarPorId(Long id);
    boolean existeCodigo(String codigo);
    List<UnidadEquipo> listar();
}
