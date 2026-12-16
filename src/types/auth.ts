/**
 * Tipos del dominio de autenticación (lado frontend).
 *
 * Son contratos internos del frontend: los nombres de campos del backend
 * se traducen en el adaptador HTTP, no aquí. Por ejemplo, el backend envía
 * `nombre` y `rol`; el adaptador los convierte en `name` y `role`.
 *
 * Reglas:
 *  - Ninguna contraseña ni token se guarda en estado persistente: la sesión
 *    la mantiene el servidor (Spring Security) mediante cookie HttpOnly.
 *  - Contrato del backend confirmado por Jean Pierre (documento del PR #12).
 */

/** Roles del sistema. No existe registro público. */
export const USER_ROLES = ['SOLICITANTE', 'LABORATORISTA'] as const;
export type UserRole = (typeof USER_ROLES)[number];

/** Comprueba que un valor recibido del backend sea un rol conocido. */
export function isUserRole(value: unknown): value is UserRole {
  return (
    typeof value === 'string' &&
    (USER_ROLES as readonly string[]).includes(value)
  );
}

/**
 * Credenciales que escribe la persona en el formulario.
 * Solo viven en memoria durante el envío; nunca se persisten.
 * El backend las recibe como `username` y `password`.
 */
export interface LoginCredentials {
  /** Nombre de usuario simple (no es correo ni cédula). */
  username: string;
  password: string;
}

/** Usuario con sesión activa. */
export interface AuthenticatedUser {
  id: number;
  /** Nombre para mostrar (el backend lo envía como `nombre`). */
  name: string;
  username: string;
  /** Rol del usuario (el backend lo envía como `rol`, sin prefijo). */
  role: UserRole;
}

/** Estado de la sesión en el frontend. */
export type AuthStatus =
  | 'checking' // aún no se sabe (por ejemplo, al abrir la aplicación)
  | 'authenticated'
  | 'unauthenticated';

/**
 * Categorías de error que la interfaz sabe mostrar.
 * Son categorías del frontend, no códigos del backend.
 */
export type AuthErrorCode =
  | 'INVALID_CREDENTIALS' // 401 al iniciar sesión
  | 'CSRF_INVALID' // 403 por token CSRF ausente o inválido (tras reintentar)
  | 'NETWORK' // no se pudo conectar con el servidor
  | 'SERVER' // el servidor respondió con un error inesperado
  | 'UNKNOWN';

export interface AuthError {
  code: AuthErrorCode;
  /** Mensaje en español, seguro para mostrar a la persona. */
  message: string;
}