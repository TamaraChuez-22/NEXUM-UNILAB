package com.nexum.unilab.adapters.memory;

import com.nexum.unilab.domain.model.CambioEstado;
import com.nexum.unilab.domain.port.HistorialRepository;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "nexum.persistencia", havingValue = "memoria", matchIfMissing = true)
public class MemoriaHistorial implements HistorialRepository {
    private final List<CambioEstado> cambios = new CopyOnWriteArrayList<>();
    private final AtomicLong siguiente = new AtomicLong(1);

    @Override
    public void registrar(CambioEstado c) {
        cambios.add(new CambioEstado(siguiente.getAndIncrement(), c.solicitudId(), c.estado(), c.fechaHora()));
    }
}
