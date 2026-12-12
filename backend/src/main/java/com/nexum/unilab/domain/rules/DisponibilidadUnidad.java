package com.nexum.unilab.domain.rules;

import com.nexum.unilab.domain.model.*;
import java.time.LocalDateTime;
import java.util.List;

public final class DisponibilidadUnidad {
    public static boolean estaDisponible(UnidadEquipo unidad, LocalDateTime inicio, LocalDateTime fin,
            List<Solicitud> deLaUnidad) {
        if (inicio == null || fin == null || !inicio.isBefore(fin)) {
            throw new IllegalArgumentException("Periodo no valido");
        }
        if (unidad.estado() != EstadoUnidad.ACTIVA) {
            return false;
        }
        return deLaUnidad.stream().noneMatch(s ->
                (s.estado() == EstadoSolicitud.APROBADA || s.estado() == EstadoSolicitud.ENTREGADA)
                && inicio.isBefore(s.fin()) && s.inicio().isBefore(fin));
    }
}
