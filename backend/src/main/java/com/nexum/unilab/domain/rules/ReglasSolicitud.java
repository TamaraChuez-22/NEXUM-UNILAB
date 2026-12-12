package com.nexum.unilab.domain.rules;

import com.nexum.unilab.domain.model.*;
import java.time.LocalDateTime;
import java.util.List;

public final class ReglasSolicitud {
    public static void validarNueva(UnidadEquipo unidad, LocalDateTime inicio, LocalDateTime fin,
            LocalDateTime ahora, List<Solicitud> deLaUnidad, List<Solicitud> delSolicitante) {
        if (inicio == null || fin == null || !inicio.isBefore(fin) || inicio.isBefore(ahora)) {
            throw new IllegalArgumentException("Periodo no valido");
        }
        if (unidad.estado() != EstadoUnidad.ACTIVA) {
            throw new IllegalStateException("La unidad esta fuera de servicio");
        }
        boolean cruce = deLaUnidad.stream().anyMatch(s ->
                (s.estado() == EstadoSolicitud.APROBADA || s.estado() == EstadoSolicitud.ENTREGADA)
                && inicio.isBefore(s.fin()) && s.inicio().isBefore(fin));
        if (cruce) {
            throw new IllegalStateException("El horario se cruza con otra reserva");
        }
        boolean vencido = delSolicitante.stream().anyMatch(s ->
                s.estado() == EstadoSolicitud.ENTREGADA && s.fin().isBefore(ahora));
        if (vencido) {
            throw new IllegalStateException("Tiene un prestamo vencido sin devolver");
        }
    }
}
