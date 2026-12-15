package com.nexum.unilab.adapters.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nexum.unilab.adapters.persistence.entity.UsuarioEntity;
import com.nexum.unilab.adapters.persistence.repository.UsuarioJpaRepository;
import com.nexum.unilab.domain.model.Rol;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Smoke integrado + aislamiento de solicitudes propias.
 * Todo pasa por HTTP real: Spring Security (login, sesión, CSRF), controladores,
 * casos de uso de Mike y PostgreSQL de prueba.
 */
@SpringBootTest
@ActiveProfiles("test")
class SolicitudesApiTest {

    /** Momento fijo para que "entregar" ocurra dentro del periodo aprobado. */
    static final LocalDateTime AHORA = LocalDateTime.of(2030, 1, 7, 8, 0);
    static final String CLAVE = "clave-sintetica-de-prueba";

    @TestConfiguration
    static class RelojDePrueba {
        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }
    }

    @Autowired WebApplicationContext contexto;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioJpaRepository usuarios;
    @Autowired PasswordEncoder encoder;

    MockMvc mvc;
    Long anaId;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        jdbc.execute("TRUNCATE historial_estados, solicitudes, unidades, usuarios RESTART IDENTITY CASCADE");
        anaId = usuarios.save(new UsuarioEntity("Ana Sintetica", "ana.sol", encoder.encode(CLAVE), Rol.SOLICITANTE)).getId();
        usuarios.save(new UsuarioEntity("Carlos Sintetico", "carlos.sol", encoder.encode(CLAVE), Rol.SOLICITANTE));
        usuarios.save(new UsuarioEntity("Luis Sintetico", "luis.lab", encoder.encode(CLAVE), Rol.LABORATORISTA));
    }

    // ---------- utilidades ----------

    String csrf(MockHttpSession s) throws Exception {
        String cuerpo = mvc.perform(get("/api/auth/csrf").session(s)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.token");
    }

    MockHttpSession login(String usuario) throws Exception {
        MockHttpSession s = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(s).header("X-CSRF-TOKEN", csrf(s))
                .param("username", usuario).param("password", CLAVE)).andExpect(status().isOk());
        return s;
    }

    /** Agrega sesión y un token CSRF vigente, como hará React antes de cada mutación. */
    MockHttpServletRequestBuilder conSesion(MockHttpServletRequestBuilder r, MockHttpSession s) throws Exception {
        return r.session(s).header("X-CSRF-TOKEN", csrf(s));
    }

    long crearUnidad(MockHttpSession lab, String codigo) throws Exception {
        String cuerpo = mvc.perform(conSesion(post("/api/unidades"), lab)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigo + "\",\"nombre\":\"Unidad " + codigo + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(cuerpo, "$.id")).longValue();
    }

    long crearSolicitud(MockHttpSession sol, long unidadId, int desdeHora, int hastaHora) throws Exception {
        String json = "{\"unidadId\":" + unidadId
                + ",\"inicio\":\"" + AHORA.plusHours(desdeHora) + "\""
                + ",\"fin\":\"" + AHORA.plusHours(hastaHora) + "\""
                + ",\"motivo\":\"Practica\"}";
        String cuerpo = mvc.perform(conSesion(post("/api/solicitudes"), sol)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(cuerpo, "$.id")).longValue();
    }

    // ---------- SMOKE ----------

    @Test
    void smokeHealthYCicloCompletoConPostgres() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());

        MockHttpSession lab = login("luis.lab");
        MockHttpSession ana = login("ana.sol");
        long unidad = crearUnidad(lab, "LAP-S1");

        // Reserva: aunque el cliente envíe otro solicitanteId, el servidor usa el de la sesión
        String cuerpo = mvc.perform(conSesion(post("/api/solicitudes"), ana)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unidadId\":" + unidad + ",\"solicitanteId\":999"
                                + ",\"inicio\":\"" + AHORA + "\",\"fin\":\"" + AHORA.plusHours(2) + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.solicitanteId").value(anaId.intValue()))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(cuerpo, "$.id")).longValue();

        mvc.perform(conSesion(patch("/api/solicitudes/" + id + "/aprobar"), lab))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROBADA"));
        mvc.perform(conSesion(patch("/api/solicitudes/" + id + "/entregar"), lab))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ENTREGADA"));
        mvc.perform(conSesion(patch("/api/solicitudes/" + id + "/devolver"), lab))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("DEVUELTA"));

        // Quedó guardado en PostgreSQL, con su historial
        assertEquals("DEVUELTA", jdbc.queryForObject("SELECT estado FROM solicitudes WHERE id = ?", String.class, id));
        assertEquals(4, jdbc.queryForObject("SELECT count(*) FROM historial_estados WHERE solicitud_id = ?", Integer.class, id));
    }

    // ---------- AISLAMIENTO ----------

    @Test
    void cadaSolicitanteSoloVeYCancelaLasSuyas() throws Exception {
        MockHttpSession lab = login("luis.lab");
        MockHttpSession ana = login("ana.sol");
        MockHttpSession carlos = login("carlos.sol");
        long unidad = crearUnidad(lab, "LAP-A1");
        long deAna = crearSolicitud(ana, unidad, 1, 3);

        mvc.perform(get("/api/solicitudes/mias").session(ana))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/solicitudes/mias").session(carlos))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        // Carlos no puede ver ni cancelar la de Ana: "no existe" (no se revela que existe)
        mvc.perform(get("/api/solicitudes/" + deAna).session(carlos)).andExpect(status().isNotFound());
        mvc.perform(conSesion(patch("/api/solicitudes/" + deAna + "/cancelar"), carlos))
                .andExpect(status().isNotFound());
        assertEquals("PENDIENTE", jdbc.queryForObject("SELECT estado FROM solicitudes WHERE id = ?", String.class, deAna));

        // Ana sí ve y cancela la suya; el laboratorista ve todas
        mvc.perform(get("/api/solicitudes/" + deAna).session(ana)).andExpect(status().isOk());
        mvc.perform(get("/api/solicitudes").session(lab))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(conSesion(patch("/api/solicitudes/" + deAna + "/cancelar"), ana))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADA"));
    }

    // ---------- PERMISOS Y REGLAS POR HTTP ----------

    @Test
    void anonimoRecibe401YRolEquivocado403() throws Exception {
        MockHttpSession anonima = new MockHttpSession();
        mvc.perform(conSesion(post("/api/solicitudes"), anonima)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/solicitudes/mias")).andExpect(status().isUnauthorized());

        MockHttpSession ana = login("ana.sol");
        mvc.perform(get("/api/solicitudes").session(ana)).andExpect(status().isForbidden());
        mvc.perform(conSesion(patch("/api/solicitudes/1/aprobar"), ana)).andExpect(status().isForbidden());

        MockHttpSession lab = login("luis.lab");
        mvc.perform(get("/api/solicitudes/mias").session(lab)).andExpect(status().isForbidden());
    }

    @Test
    void transicionInvalidaYTraslapeDan409() throws Exception {
        MockHttpSession lab = login("luis.lab");
        MockHttpSession ana = login("ana.sol");
        MockHttpSession carlos = login("carlos.sol");
        long unidad = crearUnidad(lab, "LAP-R1");
        long a = crearSolicitud(ana, unidad, 1, 3);
        long b = crearSolicitud(carlos, unidad, 2, 4);

        // Devolver algo que no se entregó
        mvc.perform(conSesion(patch("/api/solicitudes/" + a + "/devolver"), lab))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Transicion invalida desde PENDIENTE"));

        // Aprobar dos periodos que se cruzan en la misma unidad
        mvc.perform(conSesion(patch("/api/solicitudes/" + a + "/aprobar"), lab)).andExpect(status().isOk());
        mvc.perform(conSesion(patch("/api/solicitudes/" + b + "/aprobar"), lab))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El horario se cruza con otra reserva"));
    }
    // ---------- FR-03: FILTROS DEL LABORATORISTA ----------

    @Test
    void laboratoristaFiltraPorSolicitanteYRangoDeFechas() throws Exception {
        MockHttpSession lab = login("luis.lab");
        MockHttpSession ana = login("ana.sol");
        MockHttpSession carlos = login("carlos.sol");
        long unidad = crearUnidad(lab, "LAP-F1");
        long otraUnidad = crearUnidad(lab, "LAP-F2");
        crearSolicitud(ana, unidad, 1, 3);        // Ana, 09:00-11:00
        crearSolicitud(ana, otraUnidad, 24, 26);  // Ana, al día siguiente
        crearSolicitud(carlos, unidad, 4, 6);     // Carlos, 12:00-14:00
        Long carlosId = usuarios.findByUsername("carlos.sol").orElseThrow().getId();

        mvc.perform(get("/api/solicitudes").session(lab).param("solicitanteId", anaId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/solicitudes").session(lab).param("solicitanteId", carlosId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        // Solo el primer día: las dos del lunes
        mvc.perform(get("/api/solicitudes").session(lab)
                        .param("desde", AHORA.toString())
                        .param("hasta", AHORA.plusDays(1).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));

        // Combinado: Ana, solo el primer día
        mvc.perform(get("/api/solicitudes").session(lab)
                        .param("solicitanteId", anaId.toString())
                        .param("desde", AHORA.toString())
                        .param("hasta", AHORA.plusDays(1).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        // Rango al revés: 400
        mvc.perform(get("/api/solicitudes").session(lab)
                        .param("desde", AHORA.plusDays(1).toString())
                        .param("hasta", AHORA.toString()))
                .andExpect(status().isBadRequest());
    }
}
