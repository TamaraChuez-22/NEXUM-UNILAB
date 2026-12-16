package com.nexum.unilab.adapters.persistence;

import com.nexum.unilab.adapters.persistence.entity.SolicitudEntity;
import com.nexum.unilab.adapters.persistence.entity.UnidadEntity;
import com.nexum.unilab.adapters.persistence.entity.UsuarioEntity;
import com.nexum.unilab.adapters.persistence.repository.SolicitudJpaRepository;
import com.nexum.unilab.adapters.persistence.repository.UnidadJpaRepository;
import com.nexum.unilab.adapters.persistence.repository.UsuarioJpaRepository;
import com.nexum.unilab.domain.model.Solicitud;
import com.nexum.unilab.domain.port.SolicitudRepository;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Reemplaza a MemoriaSolicitudes cuando nexum.persistencia=postgres. */
@Component
@ConditionalOnProperty(name = "nexum.persistencia", havingValue = "postgres")
@Transactional(readOnly = true)
public class PostgresSolicitudes implements SolicitudRepository {

    /** Nombre de la restricción EXCLUDE de V1__esquema_inicial.sql. */
    static final String RESTRICCION_TRASLAPE = "ex_solicitudes_sin_traslape";

    private final SolicitudJpaRepository solicitudes;
    private final UnidadJpaRepository unidades;
    private final UsuarioJpaRepository usuarios;

    public PostgresSolicitudes(SolicitudJpaRepository solicitudes, UnidadJpaRepository unidades,
            UsuarioJpaRepository usuarios) {
        this.solicitudes = solicitudes;
        this.unidades = unidades;
        this.usuarios = usuarios;
    }

    @Override
    @Transactional
    public Solicitud guardar(Solicitud s) {
        SolicitudEntity entidad;
        if (s.id() == null) {
            UnidadEntity unidad = unidades.findById(s.unidadId())
                    .orElseThrow(() -> new NoSuchElementException("La unidad no existe"));
            UsuarioEntity solicitante = usuarios.findById(s.solicitanteId())
                    .orElseThrow(() -> new NoSuchElementException("El solicitante no existe"));
            entidad = new SolicitudEntity(unidad, solicitante);
        } else {
            entidad = solicitudes.findById(s.id())
                    .orElseThrow(() -> new NoSuchElementException("La solicitud no existe"));
        }
        entidad.actualizar(s.inicio(), s.fin(), s.motivo(), s.estado());
        try {
            return MapeadorPersistencia.aDominio(solicitudes.saveAndFlush(entidad));
        } catch (DataIntegrityViolationException e) {
            if (mencionaTraslape(e)) {
                // Última barrera: dos aprobaciones simultáneas que el dominio no alcanzó a ver.
                // Mismo mensaje y tipo que ReglasSolicitud, así ManejadorErrores responde 409.
                throw new IllegalStateException("El horario se cruza con otra reserva", e);
            }
            throw e;
        }
    }

    @Override
    public Optional<Solicitud> buscarPorId(Long id) {
        return solicitudes.findById(id).map(MapeadorPersistencia::aDominio);
    }

    @Override
    public List<Solicitud> listarPorUnidad(Long unidadId) {
        return solicitudes.listarPorUnidad(unidadId).stream().map(MapeadorPersistencia::aDominio).toList();
    }

    @Override
    public List<Solicitud> listarPorSolicitante(Long solicitanteId) {
        return solicitudes.listarPorSolicitante(solicitanteId).stream().map(MapeadorPersistencia::aDominio).toList();
    }

    private static boolean mencionaTraslape(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getMessage() != null && t.getMessage().contains(RESTRICCION_TRASLAPE)) {
                return true;
            }
        }
        return false;
    }
}
