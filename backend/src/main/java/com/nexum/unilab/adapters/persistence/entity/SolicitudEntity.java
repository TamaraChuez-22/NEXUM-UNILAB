package com.nexum.unilab.adapters.persistence.entity;

import com.nexum.unilab.domain.model.EstadoSolicitud;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Tabla solicitudes. Relaciones:
 *   muchas solicitudes -> una unidad   (unidad_id, FK)
 *   muchas solicitudes -> un usuario   (solicitante_id, FK)
 */
@Entity
@Table(name = "solicitudes")
public class SolicitudEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false, updatable = false)
    private UnidadEntity unidad;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false, updatable = false)
    private UsuarioEntity solicitante;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime inicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDateTime fin;

    @Column(length = 500)
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(name = "creada_en", nullable = false, updatable = false)
    private LocalDateTime creadaEn;

    @Column(name = "actualizada_en", nullable = false)
    private LocalDateTime actualizadaEn;

    protected SolicitudEntity() {
        // requerido por JPA
    }

    public SolicitudEntity(UnidadEntity unidad, UsuarioEntity solicitante) {
        this.unidad = unidad;
        this.solicitante = solicitante;
    }

    public void actualizar(LocalDateTime inicio, LocalDateTime fin, String motivo, EstadoSolicitud estado) {
        this.inicio = inicio;
        this.fin = fin;
        this.motivo = motivo;
        this.estado = estado;
    }

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        creadaEn = ahora;
        actualizadaEn = ahora;
    }

    @PreUpdate
    void alActualizar() {
        actualizadaEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public UnidadEntity getUnidad() { return unidad; }
    public UsuarioEntity getSolicitante() { return solicitante; }
    public LocalDateTime getInicio() { return inicio; }
    public LocalDateTime getFin() { return fin; }
    public String getMotivo() { return motivo; }
    public EstadoSolicitud getEstado() { return estado; }
}
