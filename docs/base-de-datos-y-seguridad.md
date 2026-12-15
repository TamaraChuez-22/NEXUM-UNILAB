# NEXUM UNILAB — Base de datos y seguridad

**Responsable:** Jean Pierre · **Rama:** `feature/jeanpierre-database-security`

## 1. Qué incluye

| Área | Ubicación (en `backend/`) |
|---|---|
| PostgreSQL con Docker (desarrollo y pruebas) | `docker-compose.yml`, `.env.example` |
| Esquema con Flyway | `src/main/resources/db/migration/V1__esquema_inicial.sql`, `V2__unidades_demo.sql` |
| Entidades JPA y relaciones | `adapters/persistence/entity/` |
| Repositorios Spring Data | `adapters/persistence/repository/` |
| Adaptadores que implementan los puertos de Mike | `adapters/persistence/Postgres*.java` |
| Spring Security | `adapters/security/` |
| Pruebas | `src/test/java/.../adapters/persistence/PersistenciaPostgresTest.java`, `.../security/SeguridadTest.java` |

## 2. Modelo de datos

```mermaid
erDiagram
    USUARIOS ||--o{ SOLICITUDES : "solicita"
    UNIDADES ||--o{ SOLICITUDES : "se reserva en"
    SOLICITUDES ||--o{ HISTORIAL_ESTADOS : "registra"
    USUARIOS { bigserial id PK
        varchar nombre
        varchar username UK
        varchar password_hash "{bcrypt}"
        varchar rol "SOLICITANTE | LABORATORISTA"
        boolean activo }
    UNIDADES { bigserial id PK
        varchar codigo UK
        varchar nombre
        text descripcion
        varchar estado "ACTIVA | FUERA_DE_SERVICIO" }
    SOLICITUDES { bigserial id PK
        bigint unidad_id FK
        bigint solicitante_id FK
        timestamp fecha_inicio
        timestamp fecha_fin
        varchar motivo
        varchar estado "PENDIENTE ... DEVUELTA" }
    HISTORIAL_ESTADOS { bigserial id PK
        bigint solicitud_id FK
        varchar estado
        timestamp fecha_hora }
```

| Clase de dominio (Mike) | Tabla | Adaptador |
|---|---|---|
| `UnidadEquipo` | `unidades` | `PostgresCatalogo` (implementa `CatalogoRepository` y `UnidadEquipoRepository`) |
| `Solicitud` | `solicitudes` | `PostgresSolicitudes` (implementa `SolicitudRepository`) |
| `CambioEstado` | `historial_estados` | `PostgresHistorial` (implementa `HistorialRepository`) |
| `Usuario` | `usuarios` | usado por Spring Security (`JpaUserDetailsService`) |

Los adaptadores se activan con `nexum.persistencia=postgres` (valor por defecto). Con `memoria` vuelven los repositorios en memoria de Mike.

### Reglas que también protege la base de datos

| Restricción | Qué impide |
|---|---|
| `ex_solicitudes_sin_traslape` (EXCLUDE + `btree_gist`) | Dos solicitudes APROBADA/ENTREGADA de la misma unidad con periodos cruzados. Rango `[inicio, fin)`: los periodos contiguos sí se permiten. Si ocurre, el adaptador lanza `IllegalStateException("El horario se cruza con otra reserva")` → 409, igual que el dominio. |
| `ck_solicitudes_periodo` | `fecha_fin <= fecha_inicio` |
| `uq_unidades_codigo`, `uq_usuarios_username` | Códigos y usuarios repetidos |
| CHECK de estados y roles | Valores que no existen en los enums |
| Claves foráneas | Solicitudes de unidades o usuarios inexistentes |

Las reglas las valida primero el dominio de Mike (core puro). La base de datos es la última barrera, por ejemplo ante dos aprobaciones simultáneas.

## 3. Cómo ejecutar (Windows PowerShell)

Requisitos: Java 21 o superior, Maven, Docker Desktop abierto.

```powershell
cd backend
Copy-Item .env.example .env     # y poner claves inventadas
notepad .env
docker compose up -d            # BD de desarrollo y BD de pruebas
mvn spring-boot:run             # Flyway crea las tablas; se crean las cuentas demo
```

Si el puerto 5432 ya está ocupado en tu PC, cambia `DB_PORT` y el puerto de `DB_URL` en `.env` (por ejemplo, a 5434).

**Cuentas sintéticas** (contraseña = `DEMO_PASSWORD` del `.env`): `solicitante1`, `solicitante2`, `laboratorista1`.

**Pruebas:**
```powershell
mvn test
```
Usan el perfil `test` contra `nexum-db-test` (puerto 5433), que es una base aislada; las tablas se vacían antes de cada prueba.

## 4. Seguridad

- **Login real** con Spring Security contra la tabla `usuarios`. No hay registro público.
- **Contraseñas** con `DelegatingPasswordEncoder` → BCrypt (adaptativo).
- **Sesión en el servidor**: cookie `JSESSIONID` HttpOnly, SameSite=Lax, 30 minutos. El id de sesión cambia al iniciar sesión.
- **CSRF activo**, con el token guardado en la sesión. Nunca se desactiva.
- **401** sin sesión · **403** con rol incorrecto · **403** con `"error":"CSRF_INVALIDO"` si falta el token o es inválido.
- **`SesionActual`** (interfaz de Mike) está implementada por `SesionSpringSecurity`: el id del usuario sale de la sesión, nunca del cliente.

### Contrato para Tamara (frontend)

| Método | Ruta | Quién | Respuesta |
|---|---|---|---|
| GET | `/api/health` | público | `{"estado":"OK"}` |
| GET | `/api/auth/csrf` | público | `{"headerName":"X-CSRF-TOKEN","token":"..."}` |
| POST | `/api/auth/login` | público + CSRF | form-urlencoded `username`, `password` → 200 `{"id","nombre","username","rol"}` o 401 |
| POST | `/api/auth/logout` | sesión + CSRF | 204 |
| GET | `/api/auth/me` | sesión | `{"id","nombre","username","rol"}` o 401 |

Reglas para React:
1. Pedir `/api/auth/csrf` **antes de cada** POST/PUT/PATCH/DELETE y enviar el token en la cabecera `X-CSRF-TOKEN`.
2. Volver a pedirlo **después del login y del logout**.
3. Nada de contraseñas ni tokens en `localStorage`.
4. Usar el proxy de Vite (`server.proxy: { '/api': 'http://localhost:8080' }`) para trabajar en el mismo origen.

```ts
async function csrf() {
  const r = await fetch('/api/auth/csrf', { credentials: 'same-origin' });
  return r.json() as Promise<{ headerName: string; token: string }>;
}

export async function login(username: string, password: string) {
  const { headerName, token } = await csrf();
  const r = await fetch('/api/auth/login', {
    method: 'POST', credentials: 'same-origin',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded', [headerName]: token },
    body: new URLSearchParams({ username, password }),
  });
  if (r.status === 401) throw new Error('Usuario o contraseña incorrectos');
  return r.json();
}

export async function mutar(url: string, method: string, body?: unknown) {
  const { headerName, token } = await csrf();
  return fetch(url, {
    method, credentials: 'same-origin',
    headers: { 'Content-Type': 'application/json', [headerName]: token },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
}

export async function logout() {
  const { headerName, token } = await csrf();
  await fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin', headers: { [headerName]: token } });
}
```

### Endpoints de solicitudes (`SolicitudesController`)

El solicitante **siempre** se toma de la sesión (`SesionActual`); si el cliente envía un `solicitanteId`, se ignora.

| Método | Ruta | Rol | Respuesta |
|---|---|---|---|
| POST | `/api/solicitudes` | SOLICITANTE | cuerpo `{"unidadId", "inicio", "fin", "motivo"}` (fechas `2030-01-07T08:00`) → 201 |
| GET | `/api/solicitudes/mias?estado=&desde=&hasta=` | SOLICITANTE | sus solicitudes, filtros opcionales por estado y rango de fechas |
| PATCH | `/api/solicitudes/{id}/cancelar` | SOLICITANTE | solo la propia; si es ajena → 404 |
| GET | `/api/solicitudes/{id}` | ambos | el solicitante solo ve la suya (ajena → 404) |
| GET | `/api/solicitudes?estado=&unidadId=&solicitanteId=&desde=&hasta=` | LABORATORISTA | todas, con filtros opcionales (FR-03) |
| PATCH | `/api/solicitudes/{id}/aprobar` · `rechazar` · `entregar` · `devolver` | LABORATORISTA | solicitud actualizada |

Filtros de fechas: formato `2030-01-07T08:00`. Devuelven las solicitudes cuyo periodo toca el rango `[desde, hasta)`. Si `desde >= hasta` → 400.

**Transacciones (NFR-07):** cada operación que cambia estado (crear, aprobar, rechazar, cancelar, entregar, devolver) se ejecuta en **una sola transacción** desde el controlador (shell imperativo). El cambio de estado y su registro en `historial_estados` se confirman juntos o se deshacen juntos. El dominio de Mike no depende de Spring.

Errores (`ManejadorErrores`): 400 datos inválidos · 404 no existe · 409 transición inválida, horario cruzado, unidad fuera de servicio o préstamo vencido. Todos con `{"mensaje": "..."}`.

### Permisos por rol (`SeguridadConfig`)

| Ruta | Rol |
|---|---|
| `GET /api/unidades/**` | cualquier usuario con sesión |
| `POST/PUT/PATCH/DELETE /api/unidades/**` | LABORATORISTA |
| `POST /api/solicitudes`, `/api/solicitudes/mias`, `/api/solicitudes/{id}/cancelar` | SOLICITANTE |
| `GET /api/solicitudes`, `/api/solicitudes/{id}/aprobar`, `rechazar`, `entregar`, `devolver` | LABORATORISTA |
| cualquier otra ruta | sesión iniciada |

## 5. Pruebas por nivel

| Nivel | Clase | Qué demuestra |
|---|---|---|
| Core | `ReglasSolicitudTest`, `TransicionesSolicitudTest` (Mike) | Reglas puras sin framework ni base de datos |
| Casos de uso | `GestionSolicitudesTest`, `GestionUnidadesTest` (Mike), `ConsultaSolicitudesTest` | Con repositorios falsos en memoria |
| Adaptadores | `PersistenciaPostgresTest` | JPA, esquema y restricciones contra PostgreSQL de prueba |
| Seguridad integrada | `SeguridadTest` | Login/logout reales, BCrypt, sesión, CSRF (sin token, token inválido, renovación tras login) y roles |
| Web + smoke | `SolicitudesApiTest` | `GET /api/health` y ciclo reserva → aprobación → entrega → devolución por HTTP con PostgreSQL; 401, 403, aislamiento entre solicitantes y filtros (FR-03) |
| Transacciones | `TransaccionSolicitudesTest` | Si falla el historial, no queda la solicitud creada ni el estado cambiado (NFR-07) |
