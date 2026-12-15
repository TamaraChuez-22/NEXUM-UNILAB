package com.nexum.unilab.application;

import com.nexum.unilab.domain.model.EstadoSolicitud;
import com.nexum.unilab.domain.model.Solicitud;
import com.nexum.unilab.domain.model.UnidadEquipo;
import com.nexum.unilab.domain.port.CatalogoRepository;
import com.nexum.unilab.domain.port.SolicitudRepository;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Caso de uso de consulta: listar, buscar y filtrar solicitudes según el perfil.
 *   - SOLICITANTE: solo las propias.
 *   - LABORATORISTA: todas.
 * Usa solo los puertos existentes (no cambia interfaces del dominio).
 */
public class ConsultaSolicitudes {

    private final CatalogoRepository catalogo;
    private final SolicitudRepository solicitudes;

    public ConsultaSolicitudes(CatalogoRepository catalogo, SolicitudRepository solicitudes) {
        this.catalogo = catalogo;
        this.solicitudes = solicitudes;
    }

    /** Solicitudes del solicitante autenticado, con filtro opcional por estado. */
    public List<Solicitud> mias(Long solicitanteId, EstadoSolicitud estado) {
        return filtrar(solicitudes.listarPorSolicitante(solicitanteId), estado, null);
    }

    /** Todas las solicitudes (laboratorista), con filtros opcionales por estado y unidad. */
    public List<Solicitud> todas(EstadoSolicitud estado, Long unidadId) {
        List<Solicitud> base = unidadId != null
                ? solicitudes.listarPorUnidad(unidadId)
                : catalogo.listar().stream()
                        .map(UnidadEquipo::id)
                        .flatMap(id -> solicitudes.listarPorUnidad(id).stream())
                        .toList();
        return filtrar(base, estado, unidadId);
    }

    /**
     * Detalle de una solicitud. Si quien consulta es un solicitante y no es el dueño,
     * responde "no existe" (404): así no se revela que la solicitud de otro existe.
     */
    public Solicitud detalle(Long id, Long usuarioId, boolean esLaboratorista) {
        Solicitud s = solicitudes.buscarPorId(id)
                .orElseThrow(() -> new NoSuchElementException("La solicitud no existe"));
        if (!esLaboratorista && !s.solicitanteId().equals(usuarioId)) {
            throw new NoSuchElementException("La solicitud no existe");
        }
        return s;
    }

    /** Función pura: filtra y ordena (más reciente primero por fecha de inicio). */
    static List<Solicitud> filtrar(List<Solicitud> lista, EstadoSolicitud estado, Long unidadId) {
        return lista.stream()
                .filter(s -> estado == null || s.estado() == estado)
                .filter(s -> unidadId == null || s.unidadId().equals(unidadId))
                .sorted(Comparator.comparing(Solicitud::inicio).reversed())
                .toList();
    }
}
