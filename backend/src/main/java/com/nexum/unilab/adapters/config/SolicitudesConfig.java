package com.nexum.unilab.adapters.config;

import com.nexum.unilab.application.ConsultaSolicitudes;
import com.nexum.unilab.domain.port.CatalogoRepository;
import com.nexum.unilab.domain.port.SolicitudRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registra el caso de uso de consulta (separado de AplicacionConfig para no tocar el archivo de Mike). */
@Configuration
public class SolicitudesConfig {

    @Bean
    public ConsultaSolicitudes consultaSolicitudes(CatalogoRepository catalogo, SolicitudRepository solicitudes) {
        return new ConsultaSolicitudes(catalogo, solicitudes);
    }
}
