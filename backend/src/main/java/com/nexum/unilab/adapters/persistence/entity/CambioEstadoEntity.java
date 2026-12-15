package com.nexum.unilab.adapters.persistence.entity;

import com.nexum.unilab.domain.model.EstadoSolicitud;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Tabla historial_estados: un registro por cada cambio de estado de una solicitud. */
@Entity
@Table(name = "historial_estados")
public class CambioEstadoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitud_id", nullable = false, updatable = false)
    private SolicitudEntity solicitud;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    protected CambioEstadoEntity() {
        // requerido por JPA
    }

    public CambioEstadoEntity(SolicitudEntity solicitud, EstadoSolicitud estado, LocalDateTime fechaHora) {
        this.solicitud = solicitud;
        this.estado = estado;
        this.fechaHora = fechaHora;
    }

    public Long getId() { return id; }
    public SolicitudEntity getSolicitud() { return solicitud; }
    public EstadoSolicitud getEstado() { return estado; }
    public LocalDateTime getFechaHora() { return fechaHora; }
}
