package com.nexum.unilab.application;

import com.nexum.unilab.domain.model.*;
import com.nexum.unilab.domain.port.*;
import com.nexum.unilab.domain.rules.DisponibilidadUnidad;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

public class GestionUnidades {
    private final CatalogoRepository catalogo;
    private final SolicitudRepository solicitudes;

    public GestionUnidades(CatalogoRepository catalogo, SolicitudRepository solicitudes) {
        this.catalogo = catalogo;
        this.solicitudes = solicitudes;
    }

    public UnidadEquipo crear(String codigo, String nombre, String descripcion) {
        if (codigo == null || codigo.isBlank() || nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("Codigo y nombre son obligatorios");
        }
        if (catalogo.existeCodigo(codigo.trim())) {
            throw new IllegalStateException("Ya existe una unidad con ese codigo");
        }
        return catalogo.guardar(new UnidadEquipo(null, codigo.trim(), nombre.trim(), descripcion, EstadoUnidad.ACTIVA));
    }

    public UnidadEquipo editar(Long id, String nombre, String descripcion) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        var u = buscar(id);
        return catalogo.guardar(new UnidadEquipo(u.id(), u.codigo(), nombre.trim(), descripcion, u.estado()));
    }

    public UnidadEquipo desactivar(Long id) {
        return cambiarEstado(id, EstadoUnidad.FUERA_DE_SERVICIO);
    }

    public UnidadEquipo activar(Long id) {
        return cambiarEstado(id, EstadoUnidad.ACTIVA);
    }

    public List<UnidadEquipo> listar() {
        return catalogo.listar();
    }

    public boolean estaDisponible(Long id, LocalDateTime inicio, LocalDateTime fin) {
        var u = buscar(id);
        return DisponibilidadUnidad.estaDisponible(u, inicio, fin, solicitudes.listarPorUnidad(id));
    }

    private UnidadEquipo cambiarEstado(Long id, EstadoUnidad estado) {
        var u = buscar(id);
        return catalogo.guardar(new UnidadEquipo(u.id(), u.codigo(), u.nombre(), u.descripcion(), estado));
    }

    private UnidadEquipo buscar(Long id) {
        return catalogo.buscarPorId(id).orElseThrow(() -> new NoSuchElementException("La unidad no existe"));
    }
}
