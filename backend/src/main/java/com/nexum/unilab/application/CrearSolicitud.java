package com.nexum.unilab.application;

import com.nexum.unilab.domain.model.*;
import com.nexum.unilab.domain.port.*;
import java.time.LocalDate;
import java.util.List;

public class CrearSolicitud {
    private final UnidadEquipoRepository unidades;
    private final SolicitudRepository solicitudes;

    public CrearSolicitud(UnidadEquipoRepository unidades, SolicitudRepository solicitudes) {
        this.unidades = unidades;
        this.solicitudes = solicitudes;
    }

    public Solicitud ejecutar(Long usuarioId, List<Long> unidadIds, LocalDate inicio, LocalDate fin) {
        if (usuarioId == null || unidadIds == null || unidadIds.isEmpty() || inicio == null || fin == null) {
            throw new IllegalArgumentException("Faltan datos");
        }
        if (inicio.isBefore(LocalDate.now()) || fin.isBefore(inicio)) {
            throw new IllegalArgumentException("Fechas incorrectas");
        }
        if (unidadIds.stream().distinct().count() != unidadIds.size()) {
            throw new IllegalArgumentException("Hay unidades repetidas");
        }
        for (Long id : unidadIds) {
            var unidad = unidades.buscarPorId(id)
                    .orElseThrow(() -> new IllegalArgumentException("La unidad no existe"));
            if (unidad.estado() != EstadoUnidad.DISPONIBLE) {
                throw new IllegalArgumentException("La unidad no esta disponible");
            }
        }
        return solicitudes.guardar(new Solicitud(null, usuarioId, List.copyOf(unidadIds), inicio, fin, EstadoSolicitud.PENDIENTE));
    }
}
