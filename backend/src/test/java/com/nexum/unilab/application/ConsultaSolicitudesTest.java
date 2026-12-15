package com.nexum.unilab.application;

import static org.junit.jupiter.api.Assertions.*;

import com.nexum.unilab.domain.model.*;
import com.nexum.unilab.domain.port.CatalogoRepository;
import com.nexum.unilab.domain.port.SolicitudRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Caso de uso con repositorios falsos en memoria (sin Spring ni base de datos). */
class ConsultaSolicitudesTest {

    LocalDateTime t = LocalDateTime.of(2030, 1, 7, 8, 0);

    List<UnidadEquipo> unidades = List.of(
            new UnidadEquipo(1L, "LAP-1", "Laptop", null, EstadoUnidad.ACTIVA),
            new UnidadEquipo(2L, "PROY-1", "Proyector", null, EstadoUnidad.ACTIVA));

    List<Solicitud> datos = List.of(
            new Solicitud(1L, 1L, 10L, t, t.plusHours(2), null, EstadoSolicitud.PENDIENTE),
            new Solicitud(2L, 2L, 10L, t.plusDays(1), t.plusDays(1).plusHours(2), null, EstadoSolicitud.APROBADA),
            new Solicitud(3L, 1L, 20L, t.plusDays(2), t.plusDays(2).plusHours(2), null, EstadoSolicitud.PENDIENTE));

    CatalogoRepository catalogo = new CatalogoRepository() {
        public UnidadEquipo guardar(UnidadEquipo u) { return u; }
        public Optional<UnidadEquipo> buscarPorId(Long id) { return unidades.stream().filter(u -> u.id().equals(id)).findFirst(); }
        public boolean existeCodigo(String c) { return false; }
        public List<UnidadEquipo> listar() { return unidades; }
    };

    SolicitudRepository solicitudes = new SolicitudRepository() {
        public Solicitud guardar(Solicitud s) { return s; }
        public Optional<Solicitud> buscarPorId(Long id) { return datos.stream().filter(s -> s.id().equals(id)).findFirst(); }
        public List<Solicitud> listarPorUnidad(Long u) { return datos.stream().filter(s -> s.unidadId().equals(u)).toList(); }
        public List<Solicitud> listarPorSolicitante(Long p) { return datos.stream().filter(s -> s.solicitanteId().equals(p)).toList(); }
    };

    ConsultaSolicitudes caso = new ConsultaSolicitudes(catalogo, solicitudes);

    @Test void solicitanteSoloVeLasSuyas() {
        assertEquals(List.of(2L, 1L), caso.mias(10L, null).stream().map(Solicitud::id).toList());
        assertEquals(List.of(3L), caso.mias(20L, null).stream().map(Solicitud::id).toList());
    }

    @Test void filtraPorEstado() {
        assertEquals(List.of(1L), caso.mias(10L, EstadoSolicitud.PENDIENTE).stream().map(Solicitud::id).toList());
        assertEquals(2, caso.todas(EstadoSolicitud.PENDIENTE, null).size());
    }

    @Test void laboratoristaVeTodasYFiltraPorUnidad() {
        assertEquals(3, caso.todas(null, null).size());
        assertEquals(List.of(3L, 1L), caso.todas(null, 1L).stream().map(Solicitud::id).toList());
    }

    @Test void detalleAjenoNoExisteParaElSolicitante() {
        assertThrows(NoSuchElementException.class, () -> caso.detalle(3L, 10L, false));
        assertEquals(3L, caso.detalle(3L, 20L, false).id());
        assertEquals(3L, caso.detalle(3L, 99L, true).id()); // el laboratorista sí la ve
    }
}
