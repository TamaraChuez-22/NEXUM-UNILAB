import type {
  AuthenticatedUser,
  AuthError,
  LoginCredentials,
} from '../../types/auth';

/**
 * Resultado de una operación de autenticación.
 * Evita lanzar excepciones: el éxito y el error se distinguen por `ok`.
 */
export type AuthResult<T> =
  | { ok: true; value: T }
  | { ok: false; error: AuthError };

/**
 * Puerto de autenticación (contrato que consume la interfaz).
 *
 * Reglas que TODA implementación debe cumplir (contrato del backend
 * confirmado por Jean Pierre, documento del PR #12):
 *  - La sesión la mantiene el servidor (Spring Security) mediante la cookie
 *    JSESSIONID, que es HttpOnly. Se usan rutas relativas (`/api/...`) y
 *    `credentials: 'same-origin'`, porque el proxy de Vite deja frontend y
 *    backend en el mismo origen.
 *  - Antes de cada POST/PUT/PATCH/DELETE se pide un token en
 *    `GET /api/auth/csrf` y se envía en la cabecera que indique `headerName`
 *    (X-CSRF-TOKEN). Se pide un token nuevo después del login y del logout.
 *  - Nunca se guardan contraseñas ni tokens (de sesión o CSRF) en
 *    localStorage, sessionStorage ni en estado persistente.
 *  - Si no se puede conectar con el servidor, el error es `NETWORK`,
 *    nunca una sesión simulada.
 *  - Si el backend responde 403 por CSRF, se pide un token nuevo y se
 *    reintenta una sola vez; si persiste, el error es `CSRF_INVALID`.
 */
export interface AuthService {
  /**
   * Consulta si ya hay una sesión activa en el servidor (`GET /api/auth/me`).
   * Una respuesta 401 significa "sin sesión": se devuelve `ok` con `null`,
   * no un error.
   */
  getCurrentUser(): Promise<AuthResult<AuthenticatedUser | null>>;

  /**
   * Inicia sesión (`POST /api/auth/login`, formulario con `username` y
   * `password`). Una respuesta 401 es `INVALID_CREDENTIALS`.
   */
  login(credentials: LoginCredentials): Promise<AuthResult<AuthenticatedUser>>;

  /** Cierra la sesión en el servidor (`POST /api/auth/logout`, 204). */
  logout(): Promise<AuthResult<void>>;
}