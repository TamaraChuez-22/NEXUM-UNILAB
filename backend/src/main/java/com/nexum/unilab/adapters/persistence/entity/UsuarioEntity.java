package com.nexum.unilab.adapters.persistence.entity;

import com.nexum.unilab.domain.model.Rol;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Tabla usuarios. Guarda el hash de la contraseña; el dominio (Usuario) nunca lo ve. */
@Entity
@Table(name = "usuarios")
public class UsuarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /** Hash del PasswordEncoder, p. ej. "{bcrypt}$2a$10$...". Nunca texto plano. */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    protected UsuarioEntity() {
        // requerido por JPA
    }

    public UsuarioEntity(String nombre, String username, String passwordHash, Rol rol) {
        this.nombre = nombre;
        this.username = username;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.activo = true;
    }

    @PrePersist
    void alCrear() {
        if (creadoEn == null) {
            creadoEn = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Rol getRol() { return rol; }
    public boolean isActivo() { return activo; }
}
