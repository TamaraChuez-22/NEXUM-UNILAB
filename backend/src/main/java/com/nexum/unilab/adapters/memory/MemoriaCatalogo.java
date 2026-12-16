package com.nexum.unilab.adapters.memory;

import com.nexum.unilab.domain.model.UnidadEquipo;
import com.nexum.unilab.domain.port.CatalogoRepository;
import com.nexum.unilab.domain.port.UnidadEquipoRepository;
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
public class MemoriaCatalogo implements CatalogoRepository, UnidadEquipoRepository {
    private final Map<Long, UnidadEquipo> datos = new ConcurrentHashMap<>();
    private final AtomicLong siguiente = new AtomicLong(1);

    @Override
    public UnidadEquipo guardar(UnidadEquipo u) {
        Long id = u.id() != null ? u.id() : siguiente.getAndIncrement();
        var guardada = new UnidadEquipo(id, u.codigo(), u.nombre(), u.descripcion(), u.estado());
        datos.put(id, guardada);
        return guardada;
    }

    @Override
    public Optional<UnidadEquipo> buscarPorId(Long id) {
        return Optional.ofNullable(datos.get(id));
    }

    @Override
    public boolean existeCodigo(String codigo) {
        return datos.values().stream().anyMatch(u -> u.codigo().equals(codigo));
    }

    @Override
    public List<UnidadEquipo> listar() {
        return datos.values().stream().sorted(Comparator.comparing(UnidadEquipo::id)).toList();
    }
}
