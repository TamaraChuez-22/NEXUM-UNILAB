package com.nexum.unilab.application;

import com.nexum.unilab.domain.model.EstadoSolicitud;
import com.nexum.unilab.domain.model.Solicitud;
import com.nexum.unilab.domain.model.UnidadEquipo;
import com.nexum.unilab.domain.port.CatalogoRepository;
import com.nexum.unilab.domain.port.SolicitudRepository;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Caso de uso de consulta: listar, buscar y filtrar solicitudes según el perfil (FR-03).
 *   - SOLICITANTE: solo las propias.
 *   - LABORATORISTA: todas, filtrando por estado, unidad, solicitante y rango de fechas.
 * Usa solo los puertos existentes (no cambia interfaces del dominio).
 */
public class ConsultaSolicitudes {

    /**
     * Filtros opcionales (null = sin filtrar).
     * desde/hasta: solicitudes cuyo periodo [inicio, fin) toca el rango [desde, hasta).
     */
    public record Filtro(EstadoSolicitud estado, Long unidadId, Long solicitanteId,
            LocalDateTime desde, LocalDateTime hasta) {

        public static Filtro vacio() {
            return new Filtro(null, null, null, null, null);
        }

        Filtro conSolicitante(Long id) {
            return new Filtro(estado, unidadId, id, desde, hasta);
        }
    }

    private final CatalogoRepository catalogo;
    private final SolicitudRepository solicitudes;

    public ConsultaSolicitudes(CatalogoRepository catalogo, SolicitudRepository solicitudes) {
        this.catalogo = catalogo;
        this.solicitudes = solicitudes;
    }

    /** Solicitudes del solicitante autenticado. El solicitante del filtro se fuerza al de la sesión. */
    public List<Solicitud> mias(Long solicitanteId, Filtro filtro) {
        Filtro f = (filtro == null ? Filtro.vacio() : filtro).conSolicitante(solicitanteId);
        return filtrar(solicitudes.listarPorSolicitante(solicitanteId), f);
    }

    /** Todas las solicitudes (laboratorista) con los filtros indicados. */
    public List<Solicitud> todas(Filtro filtro) {
        Filtro f = filtro == null ? Filtro.vacio() : filtro;
        List<Solicitud> base;
        if (f.solicitanteId() != null) {
            base = solicitudes.listarPorSolicitante(f.solicitanteId());
        } else if (f.unidadId() != null) {
            base = solicitudes.listarPorUnidad(f.unidadId());
        } else {
            base = catalogo.listar().stream()
                    .map(UnidadEquipo::id)
                    .flatMap(id -> solicitudes.listarPorUnidad(id).stream())
                    .toList();
        }
        return filtrar(base, f);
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

    /** Función pura: valida el rango, filtra y ordena (inicio más reciente primero). */
    static List<Solicitud> filtrar(List<Solicitud> lista, Filtro f) {
        if (f.desde() != null && f.hasta() != null && !f.desde().isBefore(f.hasta())) {
            throw new IllegalArgumentException("Rango de fechas no valido");
        }
        return lista.stream()
                .filter(s -> f.estado() == null || s.estado() == f.estado())
                .filter(s -> f.unidadId() == null || s.unidadId().equals(f.unidadId()))
                .filter(s -> f.solicitanteId() == null || s.solicitanteId().equals(f.solicitanteId()))
                .filter(s -> f.desde() == null || s.fin().isAfter(f.desde()))
                .filter(s -> f.hasta() == null || s.inicio().isBefore(f.hasta()))
                .sorted(Comparator.comparing(Solicitud::inicio).reversed())
                .toList();
    }
}
