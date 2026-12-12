package com.nexum.unilab.domain.rules;

import com.nexum.unilab.domain.model.*;
import java.time.LocalDateTime;
import java.util.List;

public final class TransicionesSolicitud {
    private static Solicitud con(Solicitud s, EstadoSolicitud estado) {
        return new Solicitud(s.id(), s.unidadId(), s.solicitanteId(), s.inicio(), s.fin(), s.motivo(), estado);
    }

    private static void exigir(Solicitud s, EstadoSolicitud... permitidos) {
        for (EstadoSolicitud p : permitidos) {
            if (s.estado() == p) return;
        }
        throw new IllegalStateException("Transicion invalida desde " + s.estado());
    }

    public static Solicitud aprobar(Solicitud s, UnidadEquipo unidad, LocalDateTime ahora,
            List<Solicitud> deLaUnidad, List<Solicitud> delSolicitante) {
        exigir(s, EstadoSolicitud.PENDIENTE);
        if (unidad.estado() != EstadoUnidad.ACTIVA) {
            throw new IllegalStateException("La unidad esta fuera de servicio");
        }
        boolean cruce = deLaUnidad.stream().anyMatch(o -> !o.id().equals(s.id())
                && (o.estado() == EstadoSolicitud.APROBADA || o.estado() == EstadoSolicitud.ENTREGADA)
                && s.inicio().isBefore(o.fin()) && o.inicio().isBefore(s.fin()));
        if (cruce) {
            throw new IllegalStateException("El horario se cruza con otra reserva");
        }
        boolean vencido = delSolicitante.stream().anyMatch(o ->
                o.estado() == EstadoSolicitud.ENTREGADA && o.fin().isBefore(ahora));
        if (vencido) {
            throw new IllegalStateException("Tiene un prestamo vencido sin devolver");
        }
        return con(s, EstadoSolicitud.APROBADA);
    }

    public static Solicitud rechazar(Solicitud s) {
        exigir(s, EstadoSolicitud.PENDIENTE);
        return con(s, EstadoSolicitud.RECHAZADA);
    }

    public static Solicitud cancelar(Solicitud s) {
        exigir(s, EstadoSolicitud.PENDIENTE, EstadoSolicitud.APROBADA);
        return con(s, EstadoSolicitud.CANCELADA);
    }

    public static Solicitud entregar(Solicitud s, UnidadEquipo unidad, LocalDateTime ahora) {
        exigir(s, EstadoSolicitud.APROBADA);
        if (unidad.estado() != EstadoUnidad.ACTIVA) {
            throw new IllegalStateException("La unidad esta fuera de servicio");
        }
        if (ahora.isBefore(s.inicio()) || ahora.isAfter(s.fin())) {
            throw new IllegalStateException("Fuera del periodo aprobado");
        }
        return con(s, EstadoSolicitud.ENTREGADA);
    }

    public static Solicitud devolver(Solicitud s) {
        exigir(s, EstadoSolicitud.ENTREGADA);
        return con(s, EstadoSolicitud.DEVUELTA);
    }
}
