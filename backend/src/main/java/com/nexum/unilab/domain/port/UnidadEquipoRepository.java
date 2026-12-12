package com.nexum.unilab.domain.port;

import com.nexum.unilab.domain.model.UnidadEquipo;
import java.util.Optional;

public interface UnidadEquipoRepository { Optional<UnidadEquipo> buscarPorId(Long id); }
