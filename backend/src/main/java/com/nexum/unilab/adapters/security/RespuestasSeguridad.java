package com.nexum.unilab.adapters.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

/**
 * Respuestas JSON de seguridad para la API (en vez de redirecciones HTML):
 *   200 login correcto | 401 sin sesión o credenciales incorrectas | 403 sin permiso o CSRF inválido.
 * Usa el mismo formato {"mensaje": ...} que ManejadorErrores de Mike, más un código "error".
 */
@Component
public class RespuestasSeguridad {

    public void loginCorrecto(HttpServletRequest req, HttpServletResponse res, Authentication auth) throws IOException {
        UsuarioAutenticado u = (UsuarioAutenticado) auth.getPrincipal();
        escribir(res, 200, "{\"id\":" + u.getId()
                + ",\"nombre\":\"" + json(u.getNombre())
                + "\",\"username\":\"" + json(u.getUsername())
                + "\",\"rol\":\"" + u.getRol().name() + "\"}");
    }

    public void loginFallido(HttpServletRequest req, HttpServletResponse res, AuthenticationException e)
            throws IOException {
        escribir(res, 401, error("CREDENCIALES_INVALIDAS", "Usuario o contrasena incorrectos"));
    }

    public void noAutenticado(HttpServletRequest req, HttpServletResponse res, AuthenticationException e)
            throws IOException {
        escribir(res, 401, error("NO_AUTENTICADO", "Debe iniciar sesion"));
    }

    public void accesoDenegado(HttpServletRequest req, HttpServletResponse res, AccessDeniedException e)
            throws IOException {
        if (e instanceof CsrfException) {
            escribir(res, 403, error("CSRF_INVALIDO", "Token CSRF ausente o invalido; pida uno en /api/auth/csrf"));
        } else {
            escribir(res, 403, error("ACCESO_DENEGADO", "Su perfil no tiene permiso para esta operacion"));
        }
    }

    private static String error(String codigo, String mensaje) {
        return "{\"error\":\"" + codigo + "\",\"mensaje\":\"" + json(mensaje) + "\"}";
    }

    /** Escapa comillas y barras para que el texto sea un string JSON válido. */
    private static String json(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void escribir(HttpServletResponse res, int estado, String cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(cuerpo);
    }
}
