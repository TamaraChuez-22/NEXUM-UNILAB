package com.nexum.unilab.domain.model;

import java.time.LocalDateTime;

public record Solicitud(Long id, Long unidadId, Long solicitanteId, LocalDateTime inicio, LocalDateTime fin, String motivo, EstadoSolicitud estado) {}
