package com.nexum.unilab.adapters.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;

/**
 * Seguridad de NEXUM UNILAB.
 *
 *  - Login real (formLogin) contra la tabla usuarios. Sin registro público.
 *  - Contraseñas con DelegatingPasswordEncoder: BCrypt, adaptativo ({bcrypt}$2a$10$...).
 *  - Sesión server-side (cookie JSESSIONID HttpOnly). React no guarda tokens ni contraseñas.
 *  - CSRF ACTIVO, con el token guardado en la sesión. React lo pide en GET /api/auth/csrf antes de
 *    cada POST/PUT/PATCH/DELETE y otra vez después del login y del logout.
 *  - 401 sin sesión, 403 por rol incorrecto o CSRF inválido.
 *
 * La propiedad de cada solicitud (un solicitante solo ve y cancela las suyas) la controla el
 * caso de uso con SesionActual, no esta clase.
 */
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    static final String LOGIN = "/api/auth/login";
    static final String LOGOUT = "/api/auth/logout";
    private static final String LAB = "LABORATORISTA";
    private static final String SOL = "SOLICITANTE";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, RespuestasSeguridad respuestas) throws Exception {
        http
            .csrf(csrf -> csrf.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))

            .authorizeHttpRequests(auth -> auth
                // Páginas de error internas (para que un 404 no se convierta en 401)
                .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()

                // Públicos
                .requestMatchers(HttpMethod.GET, "/api/health", "/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, LOGIN).permitAll()

                // Catálogo (UnidadesController de Mike): todos consultan, solo el laboratorista administra
                .requestMatchers(HttpMethod.GET, "/api/unidades", "/api/unidades/**").authenticated()
                .requestMatchers("/api/unidades", "/api/unidades/**").hasRole(LAB)

                // Solicitudes (propuesta de rutas para el controlador de Mike; cualquier método HTTP)
                .requestMatchers(HttpMethod.POST, "/api/solicitudes").hasRole(SOL)
                .requestMatchers("/api/solicitudes/mias").hasRole(SOL)
                .requestMatchers("/api/solicitudes/*/cancelar").hasRole(SOL)
                .requestMatchers(
                        "/api/solicitudes/*/aprobar",
                        "/api/solicitudes/*/rechazar",
                        "/api/solicitudes/*/entregar",
                        "/api/solicitudes/*/devolver").hasRole(LAB)
                .requestMatchers(HttpMethod.GET, "/api/solicitudes").hasRole(LAB)

                // Todo lo demás exige sesión
                .anyRequest().authenticated())

            .formLogin(form -> form
                .loginPage(LOGIN)                // sin página HTML por defecto
                .loginProcessingUrl(LOGIN)       // POST x-www-form-urlencoded: username, password
                .usernameParameter("username")
                .passwordParameter("password")
                .successHandler(respuestas::loginCorrecto)
                .failureHandler(respuestas::loginFallido)
                .permitAll())

            .logout(logout -> logout
                .logoutUrl(LOGOUT)               // solo POST con token CSRF
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))

            // Nuevo id de sesión al iniciar sesión: evita la fijación de sesión
            .sessionManagement(session -> session.sessionFixation(fijacion -> fijacion.changeSessionId()))

            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(respuestas::noAutenticado)
                .accessDeniedHandler(respuestas::accesoDenegado))

            // Es una API: no guardar la petición original para "redirigir después del login"
            .requestCache(cache -> cache.requestCache(new NullRequestCache()))

            // El único login es el de /api/auth/login
            .httpBasic(basic -> basic.disable());

        return http.build();
    }
}
