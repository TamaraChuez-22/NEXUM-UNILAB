package com.nexum.unilab.application;

import static org.junit.jupiter.api.Assertions.*;

import com.nexum.unilab.domain.model.*;
import com.nexum.unilab.domain.port.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GestionSolicitudesTest {
    LocalDateTime ahora = LocalDateTime.of(2026, 12, 14, 8, 0);
    Clock reloj = Clock.fixed(ahora.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    Map<Long, Solicitud> almacen = new HashMap<>();
    List<CambioEstado> cambios = new ArrayList<>();
    long siguiente = 1;

    UnidadEquipoRepository unidades = id -> id == 1L
            ? Optional.of(new UnidadEquipo(1L, "LAP-001", "Laptop", "", EstadoUnidad.ACTIVA))
            : Optional.empty();

    SolicitudRepository solicitudes = new SolicitudRepository() {
        public Solicitud guardar(Solicitud s) {
            Long id = s.id() != null ? s.id() : siguiente++;
            var g = new Solicitud(id, s.unidadId(), s.solicitanteId(), s.inicio(), s.fin(), s.motivo(), s.estado());
            almacen.put(id, g);
            return g;
        }
        public Optional<Solicitud> buscarPorId(Long id) {
            return Optional.ofNullable(almacen.get(id));
        }
        public List<Solicitud> listarPorUnidad(Long unidadId) {
            return almacen.values().stream().filter(s -> s.unidadId().equals(unidadId)).toList();
        }
        public List<Solicitud> listarPorSolicitante(Long solicitanteId) {
            return almacen.values().stream().filter(s -> s.solicitanteId().equals(solicitanteId)).toList();
        }
    };

    HistorialRepository historial = cambios::add;
    GestionSolicitudes caso = new GestionSolicitudes(unidades, solicitudes, historial, reloj);

    @Test void creaPendienteYRegistraHistorial() {
        var s = caso.crear(1L, 1L, ahora.plusHours(1), ahora.plusHours(3), "practica");
        assertNotNull(s.id());
        assertEquals(EstadoSolicitud.PENDIENTE, s.estado());
        assertEquals(1, cambios.size());
    }

    @Test void cicloCompletoHastaDevolucion() {
        var s = caso.crear(1L, 1L, ahora, ahora.plusHours(2), null);
        caso.aprobar(s.id());
        caso.entregar(s.id());
        var fin = caso.devolver(s.id());
        assertEquals(EstadoSolicitud.DEVUELTA, fin.estado());
        assertEquals(List.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.APROBADA,
                EstadoSolicitud.ENTREGADA, EstadoSolicitud.DEVUELTA),
                cambios.stream().map(CambioEstado::estado).toList());
    }

    @Test void rechazaUnidadInexistente() {
        assertThrows(NoSuchElementException.class,
                () -> caso.crear(1L, 99L, ahora.plusHours(1), ahora.plusHours(3), null));
    }

    @Test void noCancelaSolicitudAjena() {
        var s = caso.crear(1L, 1L, ahora.plusHours(1), ahora.plusHours(3), null);
        assertThrows(NoSuchElementException.class, () -> caso.cancelar(s.id(), 2L));
        assertEquals(EstadoSolicitud.PENDIENTE, almacen.get(s.id()).estado());
    }

    @Test void noApruebaDosQueSeCruzan() {
        var a = caso.crear(1L, 1L, ahora.plusHours(1), ahora.plusHours(3), null);
        var b = caso.crear(2L, 1L, ahora.plusHours(2), ahora.plusHours(4), null);
        caso.aprobar(a.id());
        assertThrows(IllegalStateException.class, () -> caso.aprobar(b.id()));
        assertEquals(EstadoSolicitud.PENDIENTE, almacen.get(b.id()).estado());
    }
}
