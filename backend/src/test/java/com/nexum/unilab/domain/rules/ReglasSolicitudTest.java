package com.nexum.unilab.domain.rules;
import static org.junit.jupiter.api.Assertions.*;
import com.nexum.unilab.domain.model.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
class ReglasSolicitudTest {
    LocalDateTime ahora = LocalDateTime.of(2026, 12, 14, 8, 0);
    void validar(EstadoUnidad estado, int desde, List<Solicitud> otras, List<Solicitud> propias) {
        var unidad = new UnidadEquipo(1L, "LAP-001", "Laptop", "", estado);
        ReglasSolicitud.validarNueva(unidad, ahora.plusHours(desde), ahora.plusHours(desde + 2), ahora, otras, propias);
    }
    List<Solicitud> una(EstadoSolicitud estado, int desde) {
        return List.of(new Solicitud(1L, 1L, 1L, ahora.plusHours(desde), ahora.plusHours(desde + 2), null, estado));
    }
    @Test void permiteContiguos() {
        assertDoesNotThrow(() -> validar(EstadoUnidad.ACTIVA, 2, una(EstadoSolicitud.APROBADA, 0), List.of()));
    }
    @Test void rechazaCruce() {
        assertThrows(IllegalStateException.class, () -> validar(EstadoUnidad.ACTIVA, 1, una(EstadoSolicitud.APROBADA, 0), List.of()));
    }
    @Test void rechazaVencido() {
        assertThrows(IllegalStateException.class, () -> validar(EstadoUnidad.ACTIVA, 1, List.of(), una(EstadoSolicitud.ENTREGADA, -5)));
    }
    @Test void rechazaFueraDeServicio() {
        assertThrows(IllegalStateException.class, () -> validar(EstadoUnidad.FUERA_DE_SERVICIO, 1, List.of(), List.of()));
    }
}
