package com.nexum.unilab.adapters.config;

import com.nexum.unilab.application.GestionSolicitudes;
import com.nexum.unilab.application.GestionUnidades;
import com.nexum.unilab.domain.port.*;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AplicacionConfig {
    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public GestionSolicitudes gestionSolicitudes(UnidadEquipoRepository unidades, SolicitudRepository solicitudes,
            HistorialRepository historial, Clock reloj) {
        return new GestionSolicitudes(unidades, solicitudes, historial, reloj);
    }

    @Bean
    public GestionUnidades gestionUnidades(CatalogoRepository catalogo, SolicitudRepository solicitudes) {
        return new GestionUnidades(catalogo, solicitudes);
    }
}
