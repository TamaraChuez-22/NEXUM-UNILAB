package com.nexum.unilab.adapters.web;

import com.nexum.unilab.application.ConsultaSolicitudes;
import com.nexum.unilab.application.GestionSolicitudes;
import com.nexum.unilab.domain.model.EstadoSolicitud;
import com.nexum.unilab.domain.model.Solicitud;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de solicitudes. Los permisos por rol están en SeguridadConfig;
 * aquí el solicitante SIEMPRE se toma de la sesión (SesionActual), nunca del cuerpo de la petición.
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudesController {

    /** Lo que envía el frontend. No incluye solicitanteId: si el cliente lo manda, se ignora. */
    public record DatosSolicitud(Long unidadId, LocalDateTime inicio, LocalDateTime fin, String motivo) {}

    private final GestionSolicitudes gestion;
    private final ConsultaSolicitudes consulta;
    private final SesionActual sesion;

    public SolicitudesController(GestionSolicitudes gestion, ConsultaSolicitudes consulta, SesionActual sesion) {
        this.gestion = gestion;
        this.consulta = consulta;
        this.sesion = sesion;
    }

    // ---------- SOLICITANTE ----------

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Solicitud crear(@RequestBody DatosSolicitud datos) {
        if (datos == null || datos.unidadId() == null) {
            throw new IllegalArgumentException("La unidad es obligatoria");
        }
        return gestion.crear(sesion.usuarioId(), datos.unidadId(), datos.inicio(), datos.fin(), datos.motivo());
    }

    @GetMapping("/mias")
    public List<Solicitud> mias(@RequestParam(required = false) EstadoSolicitud estado) {
        return consulta.mias(sesion.usuarioId(), estado);
    }

    @PatchMapping("/{id}/cancelar")
    public Solicitud cancelar(@PathVariable Long id) {
        return gestion.cancelar(id, sesion.usuarioId());
    }

    // ---------- AMBOS (el caso de uso controla la propiedad) ----------

    @GetMapping("/{id}")
    public Solicitud detalle(@PathVariable Long id, HttpServletRequest peticion) {
        return consulta.detalle(id, sesion.usuarioId(), peticion.isUserInRole("LABORATORISTA"));
    }

    // ---------- LABORATORISTA ----------

    @GetMapping
    public List<Solicitud> todas(@RequestParam(required = false) EstadoSolicitud estado,
            @RequestParam(required = false) Long unidadId) {
        return consulta.todas(estado, unidadId);
    }

    @PatchMapping("/{id}/aprobar")
    public Solicitud aprobar(@PathVariable Long id) {
        return gestion.aprobar(id);
    }

    @PatchMapping("/{id}/rechazar")
    public Solicitud rechazar(@PathVariable Long id) {
        return gestion.rechazar(id);
    }

    @PatchMapping("/{id}/entregar")
    public Solicitud entregar(@PathVariable Long id) {
        return gestion.entregar(id);
    }

    @PatchMapping("/{id}/devolver")
    public Solicitud devolver(@PathVariable Long id) {
        return gestion.devolver(id);
    }
}
