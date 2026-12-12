package com.nexum.unilab.domain.model;

import java.time.LocalDateTime;

public record Prestamo(Long id, Long solicitudId, LocalDateTime fechaEntrega, LocalDateTime fechaDevolucion, EstadoPrestamo estado) {}
