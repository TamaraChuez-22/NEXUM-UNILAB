package com.nexum.unilab.adapters.security;

import com.nexum.unilab.adapters.web.SesionActual;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Implementación de la interfaz SesionActual de Mike.
 * El id del solicitante sale SIEMPRE del usuario autenticado en el servidor,
 * nunca de un userId enviado por el cliente.
 */
@Component
public class SesionSpringSecurity implements SesionActual {

    @Override
    public Long usuarioId() {
        return usuario().getId();
    }

    /** Usuario completo (id, nombre, rol) por si el controlador necesita el rol. */
    public UsuarioAutenticado usuario() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UsuarioAutenticado u)) {
            throw new IllegalStateException("No hay un usuario autenticado");
        }
        return u;
    }
}
