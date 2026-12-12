package com.nexum.unilab.domain.model;

import java.time.LocalDateTime;

public record CambioEstado(Long id, Long solicitudId, EstadoSolicitud estado, LocalDateTime fechaHora) {}
