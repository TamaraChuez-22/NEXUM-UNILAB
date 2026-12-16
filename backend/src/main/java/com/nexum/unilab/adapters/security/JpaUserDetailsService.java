package com.nexum.unilab.adapters.security;

import com.nexum.unilab.adapters.persistence.repository.UsuarioJpaRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Spring Security lo usa en el login para buscar al usuario en PostgreSQL. */
@Service
public class JpaUserDetailsService implements UserDetailsService {

    private final UsuarioJpaRepository usuarios;

    public JpaUserDetailsService(UsuarioJpaRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return usuarios.findByUsername(username)
                .map(u -> new UsuarioAutenticado(u.getId(), u.getNombre(), u.getUsername(),
                        u.getPasswordHash(), u.getRol(), u.isActivo()))
                // Mensaje genérico: no revelar si el usuario existe.
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales invalidas"));
    }
}
