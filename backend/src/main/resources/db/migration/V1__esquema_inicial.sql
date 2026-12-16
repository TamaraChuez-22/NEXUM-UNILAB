-- =====================================================================
-- NEXUM UNILAB - Esquema inicial (PostgreSQL 16, migraciones con Flyway)
-- Responsable: Jean Pierre (base de datos y seguridad)
-- Basado en el modelo de dominio de Mike:
--   UnidadEquipo -> unidades | Usuario -> usuarios
--   Solicitud    -> solicitudes | CambioEstado -> historial_estados
-- =====================================================================

-- Permite combinar "=" (unidad) y "&&" (rango de fechas) en una restricción EXCLUDE.
-- Es una extensión "trusted": el dueño de la base puede crearla sin ser superusuario.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- ---------------------------------------------------------------------
-- USUARIOS: cuentas sintéticas, sin registro público.
-- password_hash guarda el hash del PasswordEncoder de Spring Security ({bcrypt}...).
-- ---------------------------------------------------------------------
CREATE TABLE usuarios (
    id              BIGSERIAL       PRIMARY KEY,
    nombre          VARCHAR(100)    NOT NULL,
    username        VARCHAR(50)     NOT NULL,
    password_hash   VARCHAR(255)    NOT NULL,
    rol             VARCHAR(20)     NOT NULL,
    activo          BOOLEAN         NOT NULL DEFAULT TRUE,
    creado_en       TIMESTAMP       NOT NULL DEFAULT now(),
    CONSTRAINT uq_usuarios_username UNIQUE (username),
    CONSTRAINT ck_usuarios_rol CHECK (rol IN ('SOLICITANTE', 'LABORATORISTA'))
);

-- ---------------------------------------------------------------------
-- UNIDADES: cada fila es UNA unidad física (una laptop, un proyector).
-- "estado" indica si está en servicio; la disponibilidad por fechas
-- se calcula con las solicitudes (regla de Mike: DisponibilidadUnidad).
-- ---------------------------------------------------------------------
CREATE TABLE unidades (
    id              BIGSERIAL       PRIMARY KEY,
    codigo          VARCHAR(30)     NOT NULL,
    nombre          VARCHAR(100)    NOT NULL,
    descripcion     TEXT,
    estado          VARCHAR(20)     NOT NULL DEFAULT 'ACTIVA',
    creado_en       TIMESTAMP       NOT NULL DEFAULT now(),
    actualizado_en  TIMESTAMP       NOT NULL DEFAULT now(),
    CONSTRAINT uq_unidades_codigo UNIQUE (codigo),
    CONSTRAINT ck_unidades_estado CHECK (estado IN ('ACTIVA', 'FUERA_DE_SERVICIO'))
);

-- ---------------------------------------------------------------------
-- SOLICITUDES: reserva de una unidad por un solicitante en un periodo.
-- Las transiciones las valida el dominio (TransicionesSolicitud);
-- la base de datos es la última barrera contra datos imposibles.
-- ---------------------------------------------------------------------
CREATE TABLE solicitudes (
    id              BIGSERIAL       PRIMARY KEY,
    unidad_id       BIGINT          NOT NULL,
    solicitante_id  BIGINT          NOT NULL,
    fecha_inicio    TIMESTAMP       NOT NULL,
    fecha_fin       TIMESTAMP       NOT NULL,
    motivo          VARCHAR(500),
    estado          VARCHAR(20)     NOT NULL DEFAULT 'PENDIENTE',
    creada_en       TIMESTAMP       NOT NULL DEFAULT now(),
    actualizada_en  TIMESTAMP       NOT NULL DEFAULT now(),

    CONSTRAINT fk_solicitudes_unidad
        FOREIGN KEY (unidad_id) REFERENCES unidades (id) ON DELETE RESTRICT,
    CONSTRAINT fk_solicitudes_solicitante
        FOREIGN KEY (solicitante_id) REFERENCES usuarios (id) ON DELETE RESTRICT,
    CONSTRAINT ck_solicitudes_estado CHECK (estado IN
        ('PENDIENTE', 'APROBADA', 'RECHAZADA', 'CANCELADA', 'ENTREGADA', 'DEVUELTA')),
    CONSTRAINT ck_solicitudes_periodo CHECK (fecha_fin > fecha_inicio),

    -- Regla del proyecto: dos solicitudes APROBADAS/ENTREGADAS de la misma unidad
    -- no pueden traslaparse. El rango '[)' incluye el inicio y excluye el fin:
    -- periodos contiguos (fin = inicio) NO son traslape. Las PENDIENTES no bloquean.
    CONSTRAINT ex_solicitudes_sin_traslape EXCLUDE USING gist (
        unidad_id WITH =,
        tsrange(fecha_inicio, fecha_fin, '[)') WITH &&
    ) WHERE (estado IN ('APROBADA', 'ENTREGADA'))
);

-- ---------------------------------------------------------------------
-- HISTORIAL_ESTADOS: cada cambio de estado de una solicitud (CambioEstado).
-- Sirve de auditoría: cuándo se aprobó, entregó, devolvió, etc.
-- ---------------------------------------------------------------------
CREATE TABLE historial_estados (
    id              BIGSERIAL       PRIMARY KEY,
    solicitud_id    BIGINT          NOT NULL,
    estado          VARCHAR(20)     NOT NULL,
    fecha_hora      TIMESTAMP       NOT NULL,
    CONSTRAINT fk_historial_solicitud
        FOREIGN KEY (solicitud_id) REFERENCES solicitudes (id) ON DELETE CASCADE,
    CONSTRAINT ck_historial_estado CHECK (estado IN
        ('PENDIENTE', 'APROBADA', 'RECHAZADA', 'CANCELADA', 'ENTREGADA', 'DEVUELTA'))
);

-- Índices para las consultas de los puertos de Mike
CREATE INDEX ix_solicitudes_unidad       ON solicitudes (unidad_id);        -- listarPorUnidad
CREATE INDEX ix_solicitudes_solicitante  ON solicitudes (solicitante_id);   -- listarPorSolicitante
CREATE INDEX ix_historial_solicitud      ON historial_estados (solicitud_id);
