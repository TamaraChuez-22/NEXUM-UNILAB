package com.nexum.unilab.adapters.persistence;

import com.nexum.unilab.adapters.persistence.entity.CambioEstadoEntity;
import com.nexum.unilab.adapters.persistence.repository.CambioEstadoJpaRepository;
import com.nexum.unilab.adapters.persistence.repository.SolicitudJpaRepository;
import com.nexum.unilab.domain.model.CambioEstado;
import com.nexum.unilab.domain.port.HistorialRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Reemplaza a MemoriaHistorial cuando nexum.persistencia=postgres. */
@Component
@ConditionalOnProperty(name = "nexum.persistencia", havingValue = "postgres")
public class PostgresHistorial implements HistorialRepository {

    private final CambioEstadoJpaRepository historial;
    private final SolicitudJpaRepository solicitudes;

    public PostgresHistorial(CambioEstadoJpaRepository historial, SolicitudJpaRepository solicitudes) {
        this.historial = historial;
        this.solicitudes = solicitudes;
    }

    @Override
    @Transactional
    public void registrar(CambioEstado c) {
        // getReferenceById no consulta la solicitud: solo usa su id para la FK.
        historial.save(new CambioEstadoEntity(solicitudes.getReferenceById(c.solicitudId()), c.estado(), c.fechaHora()));
    }
}
