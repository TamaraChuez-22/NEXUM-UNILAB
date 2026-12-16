package com.nexum.unilab.adapters.web;

import static org.junit.jupiter.api.Assertions.*;

import com.nexum.unilab.adapters.memory.MemoriaCatalogo;
import com.nexum.unilab.adapters.memory.MemoriaSolicitudes;
import com.nexum.unilab.application.GestionUnidades;
import com.nexum.unilab.domain.model.EstadoUnidad;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class UnidadesControllerTest {
    UnidadesController controlador = new UnidadesController(
            new GestionUnidades(new MemoriaCatalogo(), new MemoriaSolicitudes()));
    LocalDateTime ahora = LocalDateTime.of(2026, 12, 14, 8, 0);

    @Test void creaYListaUnidades() {
        var u = controlador.crear(new UnidadesController.DatosUnidad("LAP-001", "Laptop", "Dell"));
        assertEquals(EstadoUnidad.ACTIVA, u.estado());
        assertEquals(1, controlador.listar().size());
    }

    @Test void desactivaYActiva() {
        var u = controlador.crear(new UnidadesController.DatosUnidad("LAP-001", "Laptop", null));
        assertEquals(EstadoUnidad.FUERA_DE_SERVICIO, controlador.desactivar(u.id()).estado());
        assertEquals(EstadoUnidad.ACTIVA, controlador.activar(u.id()).estado());
    }

    @Test void consultaDisponibilidad() {
        var u = controlador.crear(new UnidadesController.DatosUnidad("LAP-001", "Laptop", null));
        assertTrue(controlador.disponibilidad(u.id(), ahora, ahora.plusHours(2)).get("disponible"));
        controlador.desactivar(u.id());
        assertFalse(controlador.disponibilidad(u.id(), ahora, ahora.plusHours(2)).get("disponible"));
    }

    @Test void unidadInexistenteLanzaError() {
        assertThrows(NoSuchElementException.class, () -> controlador.desactivar(99L));
    }
}
