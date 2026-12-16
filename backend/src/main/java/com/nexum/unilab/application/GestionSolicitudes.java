package com.nexum.unilab.application;

import com.nexum.unilab.domain.model.*;
import com.nexum.unilab.domain.port.*;
import com.nexum.unilab.domain.rules.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;

public class GestionSolicitudes {
    private final UnidadEquipoRepository unidades;
    private final SolicitudRepository solicitudes;
    private final HistorialRepository historial;
    private final Clock reloj;

    public GestionSolicitudes(UnidadEquipoRepository unidades, SolicitudRepository solicitudes,
            HistorialRepository historial, Clock reloj) {
        this.unidades = unidades;
        this.solicitudes = solicitudes;
        this.historial = historial;
        this.reloj = reloj;
    }

    public Solicitud crear(Long solicitanteId, Long unidadId, LocalDateTime inicio, LocalDateTime fin, String motivo) {
        var ahora = LocalDateTime.now(reloj);
        var unidad = buscarUnidad(unidadId);
        ReglasSolicitud.validarNueva(unidad, inicio, fin, ahora,
                solicitudes.listarPorUnidad(unidadId), solicitudes.listarPorSolicitante(solicitanteId));
        return guardar(new Solicitud(null, unidadId, solicitanteId, inicio, fin, motivo, EstadoSolicitud.PENDIENTE), ahora);
    }

    public Solicitud aprobar(Long id) {
        var ahora = LocalDateTime.now(reloj);
        var s = buscar(id);
        var nueva = TransicionesSolicitud.aprobar(s, buscarUnidad(s.unidadId()), ahora,
                solicitudes.listarPorUnidad(s.unidadId()), solicitudes.listarPorSolicitante(s.solicitanteId()));
        return guardar(nueva, ahora);
    }

    public Solicitud rechazar(Long id) {
        return guardar(TransicionesSolicitud.rechazar(buscar(id)), LocalDateTime.now(reloj));
    }

    public Solicitud cancelar(Long id, Long solicitanteId) {
        var s = buscar(id);
        if (!s.solicitanteId().equals(solicitanteId)) {
            throw new NoSuchElementException("La solicitud no existe");
        }
        return guardar(TransicionesSolicitud.cancelar(s), LocalDateTime.now(reloj));
    }

    public Solicitud entregar(Long id) {
        var ahora = LocalDateTime.now(reloj);
        var s = buscar(id);
        return guardar(TransicionesSolicitud.entregar(s, buscarUnidad(s.unidadId()), ahora), ahora);
    }

    public Solicitud devolver(Long id) {
        return guardar(TransicionesSolicitud.devolver(buscar(id)), LocalDateTime.now(reloj));
    }

    private Solicitud buscar(Long id) {
        return solicitudes.buscarPorId(id).orElseThrow(() -> new NoSuchElementException("La solicitud no existe"));
    }

    private UnidadEquipo buscarUnidad(Long id) {
        return unidades.buscarPorId(id).orElseThrow(() -> new NoSuchElementException("La unidad no existe"));
    }

    private Solicitud guardar(Solicitud s, LocalDateTime ahora) {
        var guardada = solicitudes.guardar(s);
        historial.registrar(new CambioEstado(null, guardada.id(), guardada.estado(), ahora));
        return guardada;
    }
}
