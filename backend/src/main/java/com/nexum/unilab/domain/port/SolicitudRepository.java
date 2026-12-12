package com.nexum.unilab.domain.port;

import com.nexum.unilab.domain.model.Solicitud;
import java.util.List;
import java.util.Optional;

public interface SolicitudRepository {
    Solicitud guardar(Solicitud solicitud);
    Optional<Solicitud> buscarPorId(Long id);
    List<Solicitud> listarPorUnidad(Long unidadId);
    List<Solicitud> listarPorSolicitante(Long solicitanteId);
}
