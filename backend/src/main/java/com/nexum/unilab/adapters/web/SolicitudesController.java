package com.nexum.unilab.adapters.web;

import com.nexum.unilab.application.ConsultaSolicitudes;
import com.nexum.unilab.application.GestionSolicitudes;
import com.nexum.unilab.domain.model.EstadoSolicitud;
import com.nexum.unilab.domain.model.Solicitud;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de solicitudes. Los permisos por rol están en SeguridadConfig;
 * aquí el solicitante SIEMPRE se toma de la sesión (SesionActual), nunca del cuerpo de la petición.
 *
 * NFR-07: cada operación que cambia estado se ejecuta en UNA transacción (shell imperativo).
 * El cambio de estado y su registro en el historial se confirman juntos o se deshacen juntos.
 * El dominio (GestionSolicitudes) sigue sin depender de Spring.
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudesController {

    /** Lo que envía el frontend. No incluye solicitanteId: si el cliente lo manda, se ignora. */
    public record DatosSolicitud(Long unidadId, LocalDateTime inicio, LocalDateTime fin, String motivo) {}

    private final GestionSolicitudes gestion;
    private final ConsultaSolicitudes consulta;
    private final SesionActual sesion;
    private final TransactionTemplate transaccion;

    public SolicitudesController(GestionSolicitudes gestion, ConsultaSolicitudes consulta, SesionActual sesion,
            PlatformTransactionManager transacciones) {
        this.gestion = gestion;
        this.consulta = consulta;
        this.sesion = sesion;
        this.transaccion = new TransactionTemplate(transacciones);
    }

    /** Ejecuta la operación completa en una sola transacción: todo o nada. */
    private Solicitud enTransaccion(Supplier<Solicitud> operacion) {
        return transaccion.execute(estado -> operacion.get());
    }

    // ---------- SOLICITANTE ----------

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Solicitud crear(@RequestBody DatosSolicitud datos) {
        if (datos == null || datos.unidadId() == null) {
            throw new IllegalArgumentException("La unidad es obligatoria");
        }
        Long solicitante = sesion.usuarioId();
        return enTransaccion(() ->
                gestion.crear(solicitante, datos.unidadId(), datos.inicio(), datos.fin(), datos.motivo()));
    }

    @GetMapping("/mias")
    public List<Solicitud> mias(
            @RequestParam(required = false) EstadoSolicitud estado,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime hasta) {
        return consulta.mias(sesion.usuarioId(), new ConsultaSolicitudes.Filtro(estado, null, null, desde, hasta));
    }

    @PatchMapping("/{id}/cancelar")
    public Solicitud cancelar(@PathVariable Long id) {
        Long solicitante = sesion.usuarioId();
        return enTransaccion(() -> gestion.cancelar(id, solicitante));
    }

    // ---------- AMBOS (el caso de uso controla la propiedad) ----------

    @GetMapping("/{id}")
    public Solicitud detalle(@PathVariable Long id, HttpServletRequest peticion) {
        return consulta.detalle(id, sesion.usuarioId(), peticion.isUserInRole("LABORATORISTA"));
    }

    // ---------- LABORATORISTA ----------

    /** FR-03: filtros opcionales por estado, unidad, solicitante y rango de fechas. */
    @GetMapping
    public List<Solicitud> todas(
            @RequestParam(required = false) EstadoSolicitud estado,
            @RequestParam(required = false) Long unidadId,
            @RequestParam(required = false) Long solicitanteId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime hasta) {
        return consulta.todas(new ConsultaSolicitudes.Filtro(estado, unidadId, solicitanteId, desde, hasta));
    }

    @PatchMapping("/{id}/aprobar")
    public Solicitud aprobar(@PathVariable Long id) {
        return enTransaccion(() -> gestion.aprobar(id));
    }

    @PatchMapping("/{id}/rechazar")
    public Solicitud rechazar(@PathVariable Long id) {
        return enTransaccion(() -> gestion.rechazar(id));
    }

    @PatchMapping("/{id}/entregar")
    public Solicitud entregar(@PathVariable Long id) {
        return enTransaccion(() -> gestion.entregar(id));
    }

    @PatchMapping("/{id}/devolver")
    public Solicitud devolver(@PathVariable Long id) {
        return enTransaccion(() -> gestion.devolver(id));
    }
}
