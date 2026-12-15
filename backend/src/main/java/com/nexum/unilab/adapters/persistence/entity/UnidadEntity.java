package com.nexum.unilab.adapters.persistence.entity;

import com.nexum.unilab.domain.model.EstadoUnidad;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Tabla unidades: cada fila es una unidad física (UnidadEquipo en el dominio). */
@Entity
@Table(name = "unidades")
public class UnidadEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(columnDefinition = "text")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoUnidad estado;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    protected UnidadEntity() {
        // requerido por JPA
    }

    public UnidadEntity(String codigo, String nombre, String descripcion, EstadoUnidad estado) {
        this.codigo = codigo;
        actualizar(nombre, descripcion, estado);
    }

    /** El código no cambia después de crear la unidad (regla de GestionUnidades.editar). */
    public void actualizar(String nombre, String descripcion, EstadoUnidad estado) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.estado = estado;
    }

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        creadoEn = ahora;
        actualizadoEn = ahora;
    }

    @PreUpdate
    void alActualizar() {
        actualizadoEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public EstadoUnidad getEstado() { return estado; }
}
