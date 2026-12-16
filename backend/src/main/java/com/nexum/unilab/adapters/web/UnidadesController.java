package com.nexum.unilab.adapters.web;

import com.nexum.unilab.application.GestionUnidades;
import com.nexum.unilab.domain.model.UnidadEquipo;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/unidades")
public class UnidadesController {
    public record DatosUnidad(String codigo, String nombre, String descripcion) {}

    private final GestionUnidades unidades;

    public UnidadesController(GestionUnidades unidades) {
        this.unidades = unidades;
    }

    @GetMapping
    public List<UnidadEquipo> listar() {
        return unidades.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UnidadEquipo crear(@RequestBody DatosUnidad datos) {
        return unidades.crear(datos.codigo(), datos.nombre(), datos.descripcion());
    }

    @PutMapping("/{id}")
    public UnidadEquipo editar(@PathVariable Long id, @RequestBody DatosUnidad datos) {
        return unidades.editar(id, datos.nombre(), datos.descripcion());
    }

    @PatchMapping("/{id}/desactivar")
    public UnidadEquipo desactivar(@PathVariable Long id) {
        return unidades.desactivar(id);
    }

    @PatchMapping("/{id}/activar")
    public UnidadEquipo activar(@PathVariable Long id) {
        return unidades.activar(id);
    }

    @GetMapping("/{id}/disponibilidad")
    public Map<String, Boolean> disponibilidad(@PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return Map.of("disponible", unidades.estaDisponible(id, inicio, fin));
    }
}
