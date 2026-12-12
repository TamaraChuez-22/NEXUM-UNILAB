package com.nexum.unilab.domain.port;

import com.nexum.unilab.domain.model.CambioEstado;

public interface HistorialRepository {
    void registrar(CambioEstado cambio);
}
