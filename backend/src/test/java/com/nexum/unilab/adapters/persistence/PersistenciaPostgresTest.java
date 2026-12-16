package com.nexum.unilab.adapters.persistence;

import static org.junit.jupiter.api.Assertions.*;

import com.nexum.unilab.adapters.persistence.entity.UsuarioEntity;
import com.nexum.unilab.adapters.persistence.repository.CambioEstadoJpaRepository;
import com.nexum.unilab.adapters.persistence.repository.UsuarioJpaRepository;
import com.nexum.unilab.application.GestionSolicitudes;
import com.nexum.unilab.domain.model.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Integración REAL contra PostgreSQL de prueba (nexum-db-test, puerto 5433).
 * Demuestra que el esquema, JPA y las restricciones de la base funcionan:
 * esto no lo puede demostrar un repositorio en memoria.
 */
@SpringBootTest
@ActiveProfiles("test")
class PersistenciaPostgresTest {

    static final LocalDateTime LUNES_8 = LocalDateTime.of(2030, 1, 7, 8, 0);
    static final LocalDateTime LUNES_10 = LUNES_8.plusHours(2);
    static final LocalDateTime LUNES_12 = LUNES_8.plusHours(4);

    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioJpaRepository usuarios;
    @Autowired CambioEstadoJpaRepository historialJpa;
    @Autowired PostgresCatalogo catalogo;
    @Autowired PostgresSolicitudes solicitudes;
    @Autowired PostgresHistorial historial;

    Long solicitanteId;
    Long unidadId;

    @BeforeEach
    void limpiarYPreparar() {
        jdbc.execute("TRUNCATE historial_estados, solicitudes, unidades, usuarios RESTART IDENTITY CASCADE");
        solicitanteId = usuarios.save(
                new UsuarioEntity("Solicitante Prueba", "sol.prueba", "{noop}no-se-usa", Rol.SOLICITANTE)).getId();
        unidadId = catalogo.guardar(
                new UnidadEquipo(null, "LAP-T1", "Laptop de prueba", "Sintetica", EstadoUnidad.ACTIVA)).id();
    }

    Solicitud nueva(LocalDateTime inicio, LocalDateTime fin, EstadoSolicitud estado) {
        return new Solicitud(null, unidadId, solicitanteId, inicio, fin, "Practica", estado);
    }

    // ---------- Catálogo ----------

    @Test
    void guardaBuscaYListaUnidades() {
        var u = catalogo.buscarPorId(unidadId).orElseThrow();
        assertEquals("LAP-T1", u.codigo());
        assertEquals(EstadoUnidad.ACTIVA, u.estado());
        assertTrue(catalogo.existeCodigo("LAP-T1"));
        assertFalse(catalogo.existeCodigo("NO-EXISTE"));
        assertEquals(1, catalogo.listar().size());
    }

    @Test
    void actualizaUnidadSinCambiarElCodigo() {
        var editada = catalogo.guardar(new UnidadEquipo(unidadId, "OTRO", "Laptop Pro", "i7", EstadoUnidad.FUERA_DE_SERVICIO));
        assertEquals("LAP-T1", editada.codigo());
        assertEquals("Laptop Pro", editada.nombre());
        assertEquals(EstadoUnidad.FUERA_DE_SERVICIO, catalogo.buscarPorId(unidadId).orElseThrow().estado());
    }

    @Test
    void codigoRepetidoEsConflicto() {
        assertThrows(IllegalStateException.class, () ->
                catalogo.guardar(new UnidadEquipo(null, "LAP-T1", "Duplicada", null, EstadoUnidad.ACTIVA)));
    }

    // ---------- Solicitudes ----------

    @Test
    void guardaYConsultaSolicitudes() {
        var s = solicitudes.guardar(nueva(LUNES_8, LUNES_10, EstadoSolicitud.PENDIENTE));
        assertNotNull(s.id());

        var leida = solicitudes.buscarPorId(s.id()).orElseThrow();
        assertEquals(unidadId, leida.unidadId());
        assertEquals(solicitanteId, leida.solicitanteId());
        assertEquals(LUNES_8, leida.inicio());
        assertEquals(EstadoSolicitud.PENDIENTE, leida.estado());

        assertEquals(1, solicitudes.listarPorUnidad(unidadId).size());
        assertEquals(1, solicitudes.listarPorSolicitante(solicitanteId).size());
        assertTrue(solicitudes.listarPorSolicitante(999L).isEmpty());
    }

    @Test
    void actualizaElEstado() {
        var s = solicitudes.guardar(nueva(LUNES_8, LUNES_10, EstadoSolicitud.PENDIENTE));
        solicitudes.guardar(new Solicitud(s.id(), unidadId, solicitanteId, LUNES_8, LUNES_10, "Practica",
                EstadoSolicitud.APROBADA));
        assertEquals(EstadoSolicitud.APROBADA, solicitudes.buscarPorId(s.id()).orElseThrow().estado());
    }

    @Test
    void laBaseRechazaDosAprobadasQueSeCruzan() {
        solicitudes.guardar(nueva(LUNES_8, LUNES_10, EstadoSolicitud.APROBADA));

        var e = assertThrows(IllegalStateException.class, () ->
                solicitudes.guardar(nueva(LUNES_8.plusHours(1), LUNES_8.plusHours(3), EstadoSolicitud.APROBADA)));
        assertEquals("El horario se cruza con otra reserva", e.getMessage());
    }

    @Test
    void laBasePermiteAprobadasContiguas() {
        solicitudes.guardar(nueva(LUNES_8, LUNES_10, EstadoSolicitud.APROBADA));
        assertDoesNotThrow(() -> solicitudes.guardar(nueva(LUNES_10, LUNES_12, EstadoSolicitud.APROBADA)));
    }

    @Test
    void lasPendientesPuedenCruzarse() {
        solicitudes.guardar(nueva(LUNES_8, LUNES_10, EstadoSolicitud.APROBADA));
        assertDoesNotThrow(() ->
                solicitudes.guardar(nueva(LUNES_8.plusHours(1), LUNES_8.plusHours(3), EstadoSolicitud.PENDIENTE)));
    }

    @Test
    void laBaseRechazaFinAntesDelInicio() {
        assertThrows(DataIntegrityViolationException.class, () ->
                solicitudes.guardar(nueva(LUNES_10, LUNES_8, EstadoSolicitud.PENDIENTE)));
    }

    // ---------- Historial ----------

    @Test
    void registraElHistorial() {
        var s = solicitudes.guardar(nueva(LUNES_8, LUNES_10, EstadoSolicitud.PENDIENTE));
        historial.registrar(new CambioEstado(null, s.id(), EstadoSolicitud.PENDIENTE, LUNES_8));

        var registros = historialJpa.listarPorSolicitud(s.id());
        assertEquals(1, registros.size());
        assertEquals(EstadoSolicitud.PENDIENTE, registros.get(0).getEstado());
    }

    // ---------- Caso de uso de Mike con PostgreSQL real ----------

    @Test
    void cicloCompletoReservaAprobacionEntregaYDevolucion() {
        // Reloj fijo: la entrega exige estar dentro del periodo aprobado.
        Clock reloj = Clock.fixed(LUNES_8.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        var caso = new GestionSolicitudes(catalogo, solicitudes, historial, reloj);

        var s = caso.crear(solicitanteId, unidadId, LUNES_8, LUNES_10, "Clase de redes");
        caso.aprobar(s.id());
        caso.entregar(s.id());
        var devuelta = caso.devolver(s.id());

        assertEquals(EstadoSolicitud.DEVUELTA, devuelta.estado());
        assertEquals(EstadoSolicitud.DEVUELTA, solicitudes.buscarPorId(s.id()).orElseThrow().estado());
        assertEquals(List.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.APROBADA,
                        EstadoSolicitud.ENTREGADA, EstadoSolicitud.DEVUELTA),
                historialJpa.listarPorSolicitud(s.id()).stream().map(c -> c.getEstado()).toList());
    }

    @Test
    void prestamoVencidoBloqueaNuevasSolicitudes() {
        // Préstamo entregado que terminó ayer y no se devolvió
        solicitudes.guardar(nueva(LUNES_8.minusDays(1), LUNES_10.minusDays(1), EstadoSolicitud.ENTREGADA));
        Clock reloj = Clock.fixed(LUNES_8.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        var caso = new GestionSolicitudes(catalogo, solicitudes, historial, reloj);

        var e = assertThrows(IllegalStateException.class,
                () -> caso.crear(solicitanteId, unidadId, LUNES_10, LUNES_12, null));
        assertEquals("Tiene un prestamo vencido sin devolver", e.getMessage());
    }
}
