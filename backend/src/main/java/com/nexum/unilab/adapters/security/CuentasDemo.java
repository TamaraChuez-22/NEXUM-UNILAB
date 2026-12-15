package com.nexum.unilab.adapters.security;

import com.nexum.unilab.adapters.persistence.entity.UsuarioEntity;
import com.nexum.unilab.adapters.persistence.repository.UsuarioJpaRepository;
import com.nexum.unilab.domain.model.Rol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea las cuentas SINTÉTICAS de demostración al arrancar, si DEMO_PASSWORD tiene valor.
 * La contraseña viene del archivo .env (nunca del repositorio) y se guarda hasheada.
 */
@Component
public class CuentasDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CuentasDemo.class);

    private final UsuarioJpaRepository usuarios;
    private final PasswordEncoder encoder;
    private final String clave;

    public CuentasDemo(UsuarioJpaRepository usuarios, PasswordEncoder encoder,
            @Value("${nexum.demo.password:}") String clave) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.clave = clave;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (clave == null || clave.isBlank()) {
            log.info("DEMO_PASSWORD vacio: no se crean cuentas demo.");
            return;
        }
        crear("Solicitante Demo Uno", "solicitante1", Rol.SOLICITANTE);
        crear("Solicitante Demo Dos", "solicitante2", Rol.SOLICITANTE);
        crear("Laboratorista Demo", "laboratorista1", Rol.LABORATORISTA);
    }

    private void crear(String nombre, String username, Rol rol) {
        if (!usuarios.existsByUsername(username)) {
            usuarios.save(new UsuarioEntity(nombre, username, encoder.encode(clave), rol));
            log.info("Cuenta demo creada: {} ({})", username, rol);
        }
    }
}
