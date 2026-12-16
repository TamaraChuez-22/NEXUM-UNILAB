package com.nexum.unilab.adapters.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nexum.unilab.adapters.persistence.entity.UsuarioEntity;
import com.nexum.unilab.adapters.persistence.repository.UsuarioJpaRepository;
import com.nexum.unilab.domain.model.Rol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Seguridad integrada: Spring Security REAL + PostgreSQL de prueba.
 * Login real con hash BCrypt guardado en la BD, sesión server-side, CSRF y roles.
 * (No usa @WithMockUser: aquí se prueba el login de verdad.)
 */
@SpringBootTest
@ActiveProfiles("test")
class SeguridadTest {

    /** Contraseña sintética solo para pruebas. */
    static final String CLAVE = "clave-sintetica-de-prueba";

    @Autowired WebApplicationContext contexto;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioJpaRepository usuarios;
    @Autowired PasswordEncoder encoder;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        jdbc.execute("TRUNCATE historial_estados, solicitudes, unidades, usuarios RESTART IDENTITY CASCADE");
        usuarios.save(new UsuarioEntity("Ana Sintetica", "ana.sol", encoder.encode(CLAVE), Rol.SOLICITANTE));
        usuarios.save(new UsuarioEntity("Luis Sintetico", "luis.lab", encoder.encode(CLAVE), Rol.LABORATORISTA));
    }

    // ---------- utilidades ----------

    String pedirCsrf(MockHttpSession sesion) throws Exception {
        String cuerpo = mvc.perform(get("/api/auth/csrf").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.token");
    }

    MockHttpSession iniciarSesion(String usuario) throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(sesion)
                        .header("X-CSRF-TOKEN", pedirCsrf(sesion))
                        .param("username", usuario)
                        .param("password", CLAVE))
                .andExpect(status().isOk());
        return sesion;
    }

    // ---------- PasswordEncoder ----------

    @Test
    void lasContrasenasSeGuardanConHashAdaptativo() {
        String hash = usuarios.findByUsername("ana.sol").orElseThrow().getPasswordHash();
        assertTrue(hash.startsWith("{bcrypt}"));
        assertFalse(hash.contains(CLAVE));
        assertTrue(encoder.matches(CLAVE, hash));
        assertNotEquals(hash, encoder.encode(CLAVE)); // sal aleatoria
    }

    // ---------- públicos y 401 ----------

    @Test
    void healthEsPublico() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void anonimoRecibe401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/unidades")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("NO_AUTENTICADO"));
    }

    // ---------- login ----------

    @Test
    void loginCorrectoCreaSesionSinExponerCredenciales() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(sesion)
                        .header("X-CSRF-TOKEN", pedirCsrf(sesion))
                        .param("username", "ana.sol")
                        .param("password", CLAVE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana.sol"))
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mvc.perform(get("/api/auth/me").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana Sintetica"));
    }

    @Test
    void claveIncorrectaRecibe401() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(sesion)
                        .header("X-CSRF-TOKEN", pedirCsrf(sesion))
                        .param("username", "ana.sol")
                        .param("password", "otra-clave"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("CREDENCIALES_INVALIDAS"));
        mvc.perform(get("/api/auth/me").session(sesion)).andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioInexistenteRecibeElMismo401() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(sesion)
                        .header("X-CSRF-TOKEN", pedirCsrf(sesion))
                        .param("username", "no.existe")
                        .param("password", CLAVE))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("CREDENCIALES_INVALIDAS"));
    }

    // ---------- CSRF ----------

    @Test
    void loginSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/api/auth/login").param("username", "ana.sol").param("password", CLAVE))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CSRF_INVALIDO"));
    }

    @Test
    void mutacionConTokenInvalidoEsRechazada() throws Exception {
        MockHttpSession sesion = iniciarSesion("luis.lab");
        mvc.perform(post("/api/unidades").session(sesion)
                        .header("X-CSRF-TOKEN", "token-inventado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"X-1\",\"nombre\":\"X\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CSRF_INVALIDO"));
    }

    @Test
    void elTokenSeRenuevaDespuesDelLogin() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        String tokenAntes = pedirCsrf(sesion);
        mvc.perform(post("/api/auth/login").session(sesion)
                        .header("X-CSRF-TOKEN", tokenAntes)
                        .param("username", "ana.sol")
                        .param("password", CLAVE))
                .andExpect(status().isOk());

        // El token de antes del login ya no sirve
        mvc.perform(post("/api/auth/logout").session(sesion).header("X-CSRF-TOKEN", tokenAntes))
                .andExpect(status().isForbidden());
        // Con uno nuevo sí
        mvc.perform(post("/api/auth/logout").session(sesion).header("X-CSRF-TOKEN", pedirCsrf(sesion)))
                .andExpect(status().isNoContent());
    }

    // ---------- logout ----------

    @Test
    void logoutCierraLaSesion() throws Exception {
        MockHttpSession sesion = iniciarSesion("ana.sol");
        mvc.perform(post("/api/auth/logout").session(sesion).header("X-CSRF-TOKEN", pedirCsrf(sesion)))
                .andExpect(status().isNoContent());
        assertTrue(sesion.isInvalid());
        // Después del logout se puede pedir un token nuevo con una sesión nueva
        assertFalse(pedirCsrf(new MockHttpSession()).isBlank());
    }

    // ---------- roles: 403 y permisos correctos ----------

    @Test
    void solicitanteConsultaCatalogoPeroNoLoAdministra() throws Exception {
        MockHttpSession sesion = iniciarSesion("ana.sol");

        mvc.perform(get("/api/unidades").session(sesion)).andExpect(status().isOk());

        mvc.perform(post("/api/unidades").session(sesion)
                        .header("X-CSRF-TOKEN", pedirCsrf(sesion))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"LAP-9\",\"nombre\":\"Laptop\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCESO_DENEGADO"));
    }

    @Test
    void laboratoristaCreaUnidadEnPostgres() throws Exception {
        MockHttpSession sesion = iniciarSesion("luis.lab");

        mvc.perform(post("/api/unidades").session(sesion)
                        .header("X-CSRF-TOKEN", pedirCsrf(sesion))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"PROY-9\",\"nombre\":\"Proyector\",\"descripcion\":\"HDMI\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("PROY-9"))
                .andExpect(jsonPath("$.estado").value("ACTIVA"));

        Integer filas = jdbc.queryForObject("SELECT count(*) FROM unidades WHERE codigo = 'PROY-9'", Integer.class);
        assertEquals(1, filas);
    }

    @Test
    void laboratoristaNoCreaSolicitudesYSolicitanteNoAprueba() throws Exception {
        MockHttpSession lab = iniciarSesion("luis.lab");
        mvc.perform(post("/api/solicitudes").session(lab).header("X-CSRF-TOKEN", pedirCsrf(lab)))
                .andExpect(status().isForbidden());

        MockHttpSession sol = iniciarSesion("ana.sol");
        mvc.perform(post("/api/solicitudes/1/aprobar").session(sol).header("X-CSRF-TOKEN", pedirCsrf(sol)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/solicitudes").session(sol))
                .andExpect(status().isForbidden());
    }

    @Test
    void sesionActualEntregaElIdDelUsuarioAutenticado() throws Exception {
        MockHttpSession sesion = iniciarSesion("ana.sol");
        Long idEsperado = usuarios.findByUsername("ana.sol").orElseThrow().getId();
        mvc.perform(get("/api/auth/me").session(sesion))
                .andExpect(jsonPath("$.id").value(idEsperado.intValue()));
    }
}
