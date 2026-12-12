package com.nexum.unilab.application;

import static org.junit.jupiter.api.Assertions.*;

import com.nexum.unilab.domain.model.*;
import com.nexum.unilab.domain.port.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GestionUnidadesTest {
    LocalDateTime ahora = LocalDateTime.of(2026, 12, 14, 8, 0);
    Map<Long, UnidadEquipo> datos = new HashMap<>();
    List<Solicitud> reservas = new ArrayList<>();
    long siguiente = 1;

    CatalogoRepository catalogo = new CatalogoRepository() {
        public UnidadEquipo guardar(UnidadEquipo u) {
            Long id = u.id() != null ? u.id() : siguiente++;
            var g = new UnidadEquipo(id, u.codigo(), u.nombre(), u.descripcion(), u.estado());
            datos.put(id, g);
            return g;
        }
        public Optional<UnidadEquipo> buscarPorId(Long id) {
            return Optional.ofNullable(datos.get(id));
        }
        public boolean existeCodigo(String codigo) {
            return datos.values().stream().anyMatch(u -> u.codigo().equals(codigo));
        }
        public List<UnidadEquipo> listar() {
            return new ArrayList<>(datos.values());
        }
    };

    SolicitudRepository solicitudes = new SolicitudRepository() {
        public Solicitud guardar(Solicitud s) {
            reservas.add(s);
            return s;
        }
        public Optional<Solicitud> buscarPorId(Long id) {
            return reservas.stream().filter(s -> s.id().equals(id)).findFirst();
        }
        public List<Solicitud> listarPorUnidad(Long unidadId) {
            return reservas.stream().filter(s -> s.unidadId().equals(unidadId)).toList();
        }
        public List<Solicitud> listarPorSolicitante(Long solicitanteId) {
            return reservas.stream().filter(s -> s.solicitanteId().equals(solicitanteId)).toList();
        }
    };

    GestionUnidades caso = new GestionUnidades(catalogo, solicitudes);

    void reservar(Long unidadId, EstadoSolicitud estado) {
        reservas.add(new Solicitud(1L, unidadId, 1L, ahora, ahora.plusHours(2), null, estado));
    }

    @Test void creaUnidadActiva() {
        var u = caso.crear("LAP-001", "Laptop", "Dell");
        assertEquals(EstadoUnidad.ACTIVA, u.estado());
        assertEquals(1, caso.listar().size());
    }

    @Test void rechazaCodigoRepetido() {
        caso.crear("LAP-001", "Laptop", null);
        assertThrows(IllegalStateException.class, () -> caso.crear("LAP-001", "Otra", null));
    }

    @Test void editaSinCambiarElCodigo() {
        var u = caso.crear("LAP-001", "Laptop", null);
        var e = caso.editar(u.id(), "Laptop Pro", "i7");
        assertEquals("LAP-001", e.codigo());
        assertEquals("Laptop Pro", e.nombre());
    }

    @Test void desactivaYReactiva() {
        var u = caso.crear("LAP-001", "Laptop", null);
        assertEquals(EstadoUnidad.FUERA_DE_SERVICIO, caso.desactivar(u.id()).estado());
        assertEquals(EstadoUnidad.ACTIVA, caso.activar(u.id()).estado());
    }

    @Test void fueraDeServicioNoEstaDisponible() {
        var u = caso.crear("LAP-001", "Laptop", null);
        caso.desactivar(u.id());
        assertFalse(caso.estaDisponible(u.id(), ahora, ahora.plusHours(2)));
    }

    @Test void contiguoSiYCruceNo() {
        var u = caso.crear("LAP-001", "Laptop", null);
        reservar(u.id(), EstadoSolicitud.APROBADA);
        assertTrue(caso.estaDisponible(u.id(), ahora.plusHours(2), ahora.plusHours(4)));
        assertFalse(caso.estaDisponible(u.id(), ahora.plusHours(1), ahora.plusHours(3)));
    }

    @Test void pendienteNoBloquea() {
        var u = caso.crear("LAP-001", "Laptop", null);
        reservar(u.id(), EstadoSolicitud.PENDIENTE);
        assertTrue(caso.estaDisponible(u.id(), ahora, ahora.plusHours(2)));
    }
}
