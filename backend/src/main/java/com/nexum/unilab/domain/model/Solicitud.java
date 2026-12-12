package com.nexum.unilab.domain.model;

import java.time.LocalDate;
import java.util.List;

public record Solicitud(Long id, Long usuarioId, List<Long> unidadIds, LocalDate fechaInicio, LocalDate fechaFin, EstadoSolicitud estado) {}
