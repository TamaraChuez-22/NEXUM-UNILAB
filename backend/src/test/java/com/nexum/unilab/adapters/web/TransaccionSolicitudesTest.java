package com.nexum.unilab.adapters.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nexum.unilab.adapters.persistence.PostgresCatalogo;
import com.nexum.unilab.adapters.persistence.PostgresSolicitudes;
import com.nexum.unilab.adapters.persistence.entity.UsuarioEntity;
import com.nexum.unilab.adapters.persistence.repository.UsuarioJpaRepository;
import com.nexum.unilab.domain.model.*;
import com.nexum.unilab.domain.port.HistorialRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * NFR-07: el cambio de estado y su historial se guardan en la MISMA transacción.
 * Aquí el historial siempre falla (simulado). Sin transacción única, la solicitud quedaría
 * guardada o con el estado cambiado pero sin registro; con la transacción, todo se deshace.
 */
@SpringBootTest
@ActiveProfiles("test")
class TransaccionSolicitudesTest {

    static final LocalDateTime AHORA = LocalDateTime.of(2030, 1, 7, 8, 0);
    static final String CLAVE = "clave-sintetica-de-prueba";

    /** Error propio para distinguirlo de los que maneja ManejadorErrores. */
    static class FalloSimulado extends RuntimeException {
        FalloSimulado() { super("Fallo simulado del historial"); }
    }

    @TestConfiguration
    static class Configuracion {
        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }

        /** Reemplaza al historial real: siempre falla al registrar. */
        @Bean
        @Primary
        HistorialRepository historialQueFalla() {
            return cambio -> { throw new FalloSimulado(); };
        }
    }

    @Autowired WebApplicationContext contexto;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioJpaRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired PostgresCatalogo catalogo;
    @Autowired PostgresSolicitudes solicitudes;

    MockMvc mvc;
    Long anaId;
    Long unidadId;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        jdbc.execute("TRUNCATE historial_estados, solicitudes, unidades, usuarios RESTART IDENTITY CASCADE");
        anaId = usuarios.save(new UsuarioEntity("Ana Sintetica", "ana.sol", encoder.encode(CLAVE), Rol.SOLICITANTE)).getId();
        usuarios.save(new UsuarioEntity("Luis Sintetico", "luis.lab", encoder.encode(CLAVE), Rol.LABORATORISTA));
        unidadId = catalogo.guardar(new UnidadEquipo(null, "LAP-TX", "Laptop", null, EstadoUnidad.ACTIVA)).id();
    }

    String csrf(MockHttpSession s) throws Exception {
        return JsonPath.read(mvc.perform(get("/api/auth/csrf").session(s))
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    MockHttpSession login(String usuario) throws Exception {
        MockHttpSession s = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(s).header("X-CSRF-TOKEN", csrf(s))
                .param("username", usuario).param("password", CLAVE)).andExpect(status().isOk());
        return s;
    }

    /** La petición debe fallar: o MockMvc relanza el error, o responde 5xx. */
    void debeFallar(RequestBuilder peticion) {
        try {
            int codigo = mvc.perform(peticion).andReturn().getResponse().getStatus();
            assertTrue(codigo >= 500, "Se esperaba un error del servidor, llegó " + codigo);
        } catch (Exception esperado) {
            // MockMvc relanza las excepciones no manejadas: es el fallo simulado
        }
    }

    @Test
    void siFallaElHistorialNoQuedaLaSolicitudCreada() throws Exception {
        MockHttpSession ana = login("ana.sol");

        debeFallar(post("/api/solicitudes").session(ana).header("X-CSRF-TOKEN", csrf(ana))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"unidadId\":" + unidadId + ",\"inicio\":\"" + AHORA.plusHours(1)
                        + "\",\"fin\":\"" + AHORA.plusHours(3) + "\"}"));

        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM solicitudes", Integer.class));
    }

    @Test
    void siFallaElHistorialElEstadoNoCambia() throws Exception {
        // Solicitud pendiente guardada directamente (sin pasar por el historial)
        Long id = solicitudes.guardar(new Solicitud(null, unidadId, anaId, AHORA.plusHours(1), AHORA.plusHours(3),
                "Practica", EstadoSolicitud.PENDIENTE)).id();
        MockHttpSession lab = login("luis.lab");

        debeFallar(patch("/api/solicitudes/" + id + "/aprobar").session(lab).header("X-CSRF-TOKEN", csrf(lab)));

        assertEquals("PENDIENTE", jdbc.queryForObject("SELECT estado FROM solicitudes WHERE id = ?", String.class, id));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM historial_estados", Integer.class));
    }
}
