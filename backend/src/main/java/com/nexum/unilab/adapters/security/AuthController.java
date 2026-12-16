package com.nexum.unilab.adapters.security;

import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login y logout los procesa Spring Security directamente (ver SeguridadConfig):
 *   POST /api/auth/login   form-urlencoded (username, password) + cabecera X-CSRF-TOKEN
 *   POST /api/auth/logout  + cabecera X-CSRF-TOKEN
 * Aquí solo se entrega el token CSRF y el usuario en sesión.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record UsuarioSesion(Long id, String nombre, String username, String rol) {}

    /** Token CSRF vigente para la sesión actual (anónima o autenticada). */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    /** Usuario en sesión. Sin sesión, Spring Security responde 401 antes de llegar aquí. */
    @GetMapping("/me")
    public UsuarioSesion me(@AuthenticationPrincipal UsuarioAutenticado u) {
        return new UsuarioSesion(u.getId(), u.getNombre(), u.getUsername(), u.getRol().name());
    }
}
