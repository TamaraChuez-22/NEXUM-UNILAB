package com.nexum.unilab.adapters.security;

import com.nexum.unilab.domain.model.Rol;
import java.io.Serial;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Usuario que Spring Security guarda en la sesión del servidor después del login.
 * Implementa CredentialsContainer: Spring borra el hash después de autenticar,
 * así la sesión no conserva ni siquiera el hash de la contraseña.
 */
public class UsuarioAutenticado implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nombre;
    private final String username;
    private String passwordHash;
    private final Rol rol;
    private final boolean activo;

    public UsuarioAutenticado(Long id, String nombre, String username, String passwordHash, Rol rol, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.username = username;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.activo = activo;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public Rol getRol() { return rol; }

    /** hasRole("LABORATORISTA") busca la autoridad "ROLE_LABORATORISTA". */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return activo; }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }
}
