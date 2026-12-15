package com.nexum.unilab.adapters.persistence;

import com.nexum.unilab.adapters.persistence.entity.CambioEstadoEntity;
import com.nexum.unilab.adapters.persistence.entity.SolicitudEntity;
import com.nexum.unilab.adapters.persistence.entity.UnidadEntity;
import com.nexum.unilab.domain.model.CambioEstado;
import com.nexum.unilab.domain.model.Solicitud;
import com.nexum.unilab.domain.model.UnidadEquipo;

/**
 * Traduce entidades JPA (shell) a records del dominio de Mike (core).
 * Si Mike cambia los campos de sus records, solo hay que ajustar esta clase.
 */
final class MapeadorPersistencia {

    private MapeadorPersistencia() {
    }

    static UnidadEquipo aDominio(UnidadEntity e) {
        return new UnidadEquipo(e.getId(), e.getCodigo(), e.getNombre(), e.getDescripcion(), e.getEstado());
    }

    static Solicitud aDominio(SolicitudEntity e) {
        // getId() sobre una relación LAZY no dispara una consulta extra en Hibernate.
        return new Solicitud(e.getId(), e.getUnidad().getId(), e.getSolicitante().getId(),
                e.getInicio(), e.getFin(), e.getMotivo(), e.getEstado());
    }

    static CambioEstado aDominio(CambioEstadoEntity e) {
        return new CambioEstado(e.getId(), e.getSolicitud().getId(), e.getEstado(), e.getFechaHora());
    }
}
