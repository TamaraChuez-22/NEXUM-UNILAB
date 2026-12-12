package com.nexum.unilab.application;

import static org.junit.jupiter.api.Assertions.*;

import com.nexum.unilab.domain.model.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CrearSolicitudTest {
    private final CrearSolicitud caso = new CrearSolicitud(
            id -> Optional.of(new UnidadEquipo(id, 1L, "MUL-001",
                    id == 10L ? EstadoUnidad.DISPONIBLE : EstadoUnidad.PRESTADO)),
            solicitud -> solicitud);
    private final LocalDate hoy = LocalDate.now();

    @Test
    void creaSolicitudPendiente() {
        var resultado = caso.ejecutar(1L, List.of(10L), hoy, hoy.plusDays(2));
        assertEquals(EstadoSolicitud.PENDIENTE, resultado.estado());
    }

    @Test
    void rechazaUnidadPrestada() {
        assertThrows(IllegalArgumentException.class,
                () -> caso.ejecutar(1L, List.of(11L), hoy, hoy.plusDays(2)));
    }
}
