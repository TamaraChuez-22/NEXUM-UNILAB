package com.nexum.unilab.adapters.memory;

import com.nexum.unilab.domain.model.Solicitud;
import com.nexum.unilab.domain.port.SolicitudRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "nexum.persistencia", havingValue = "memoria", matchIfMissing = true)
public class MemoriaSolicitudes implements SolicitudRepository {
    private final Map<Long, Solicitud> datos = new ConcurrentHashMap<>();
    private final AtomicLong siguiente = new AtomicLong(1);

    @Override
    public Solicitud guardar(Solicitud s) {
        Long id = s.id() != null ? s.id() : siguiente.getAndIncrement();
        var guardada = new Solicitud(id, s.unidadId(), s.solicitanteId(), s.inicio(), s.fin(), s.motivo(), s.estado());
        datos.put(id, guardada);
        return guardada;
    }

    @Override
    public Optional<Solicitud> buscarPorId(Long id) {
        return Optional.ofNullable(datos.get(id));
    }

    @Override
    public List<Solicitud> listarPorUnidad(Long unidadId) {
        return datos.values().stream().filter(s -> s.unidadId().equals(unidadId))
                .sorted(Comparator.comparing(Solicitud::id)).toList();
    }

    @Override
    public List<Solicitud> listarPorSolicitante(Long solicitanteId) {
        return datos.values().stream().filter(s -> s.solicitanteId().equals(solicitanteId))
                .sorted(Comparator.comparing(Solicitud::id)).toList();
    }
}
