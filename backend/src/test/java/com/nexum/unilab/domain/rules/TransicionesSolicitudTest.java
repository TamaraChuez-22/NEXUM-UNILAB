package com.nexum.unilab.domain.rules;
import static org.junit.jupiter.api.Assertions.*;
import com.nexum.unilab.domain.model.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
class TransicionesSolicitudTest {
    LocalDateTime ahora = LocalDateTime.of(2026, 12, 14, 8, 0);
    UnidadEquipo activa = new UnidadEquipo(1L, "LAP-001", "Laptop", "", EstadoUnidad.ACTIVA);
    UnidadEquipo fuera = new UnidadEquipo(1L, "LAP-001", "Laptop", "", EstadoUnidad.FUERA_DE_SERVICIO);
    Solicitud sol(long id, EstadoSolicitud estado, int desde) {
        return new Solicitud(id, 1L, 1L, ahora.plusHours(desde), ahora.plusHours(desde + 2), null, estado);
    }
    @Test void apruebaPendiente() {
        var r = TransicionesSolicitud.aprobar(sol(1, EstadoSolicitud.PENDIENTE, 1), activa, ahora, List.of(), List.of());
        assertEquals(EstadoSolicitud.APROBADA, r.estado());
    }
    @Test void apruebaContigua() {
        var otra = sol(2, EstadoSolicitud.APROBADA, -1);
        assertDoesNotThrow(() -> TransicionesSolicitud.aprobar(sol(1, EstadoSolicitud.PENDIENTE, 1), activa, ahora, List.of(otra), List.of()));
    }
    @Test void rechazaAprobarConCruce() {
        var otra = sol(2, EstadoSolicitud.APROBADA, 0);
        assertThrows(IllegalStateException.class, () -> TransicionesSolicitud.aprobar(sol(1, EstadoSolicitud.PENDIENTE, 1), activa, ahora, List.of(otra), List.of()));
    }
    @Test void rechazaAprobarFueraDeServicio() {
        assertThrows(IllegalStateException.class, () -> TransicionesSolicitud.aprobar(sol(1, EstadoSolicitud.PENDIENTE, 1), fuera, ahora, List.of(), List.of()));
    }
    @Test void rechazaSoloPendiente() {
        assertEquals(EstadoSolicitud.RECHAZADA, TransicionesSolicitud.rechazar(sol(1, EstadoSolicitud.PENDIENTE, 1)).estado());
        assertThrows(IllegalStateException.class, () -> TransicionesSolicitud.rechazar(sol(1, EstadoSolicitud.APROBADA, 1)));
    }
    @Test void cancelaPendienteYAprobada() {
        assertEquals(EstadoSolicitud.CANCELADA, TransicionesSolicitud.cancelar(sol(1, EstadoSolicitud.PENDIENTE, 1)).estado());
        assertEquals(EstadoSolicitud.CANCELADA, TransicionesSolicitud.cancelar(sol(1, EstadoSolicitud.APROBADA, 1)).estado());
    }
    @Test void noCancelaEntregada() {
        assertThrows(IllegalStateException.class, () -> TransicionesSolicitud.cancelar(sol(1, EstadoSolicitud.ENTREGADA, 1)));
    }
    @Test void entregaDentroDelPeriodo() {
        var r = TransicionesSolicitud.entregar(sol(1, EstadoSolicitud.APROBADA, 1), activa, ahora.plusHours(2));
        assertEquals(EstadoSolicitud.ENTREGADA, r.estado());
    }
    @Test void noEntregaSinAprobar() {
        assertThrows(IllegalStateException.class, () -> TransicionesSolicitud.entregar(sol(1, EstadoSolicitud.PENDIENTE, 1), activa, ahora.plusHours(2)));
    }
    @Test void devuelveSoloEntregada() {
        assertEquals(EstadoSolicitud.DEVUELTA, TransicionesSolicitud.devolver(sol(1, EstadoSolicitud.ENTREGADA, 1)).estado());
        assertThrows(IllegalStateException.class, () -> TransicionesSolicitud.devolver(sol(1, EstadoSolicitud.APROBADA, 1)));
    }
}
