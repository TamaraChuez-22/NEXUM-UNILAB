package com.nexum.unilab.adapters.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class ManejadorErroresTest {
    ManejadorErrores manejador = new ManejadorErrores();

    @Test void datosInvalidosDan400() {
        var r = manejador.datosInvalidos(new IllegalArgumentException("Periodo no valido"));
        assertEquals(400, r.getStatusCode().value());
        assertEquals("Periodo no valido", r.getBody().get("mensaje"));
    }

    @Test void conflictoDa409() {
        var r = manejador.conflicto(new IllegalStateException("El horario se cruza con otra reserva"));
        assertEquals(409, r.getStatusCode().value());
    }

    @Test void noExisteDa404() {
        var r = manejador.noExiste(new NoSuchElementException("La solicitud no existe"));
        assertEquals(404, r.getStatusCode().value());
    }
}
