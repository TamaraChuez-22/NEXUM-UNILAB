import { AUTH_ENDPOINTS } from '../../config/endpoints';
import { isUserRole } from '../../types/auth';
import type {
  AuthenticatedUser,
  AuthError,
  AuthErrorCode,
  LoginCredentials,
} from '../../types/auth';
import type { AuthResult, AuthService } from '../contracts/AuthService';
import { fetchCsrfToken } from './csrf';

/**
 * Implementación del puerto AuthService con `fetch`, según el contrato del
 * backend confirmado por Jean Pierre (documento del PR #12).
 *
 *  - Sesión por cookie HttpOnly del servidor; nada se guarda en el navegador.
 *  - Rutas relativas: las atiende el proxy de Vite (mismo origen).
 *  - CSRF: se pide un token nuevo antes de cada POST (login y logout), así que
 *    después de ambos el siguiente POST ya usa un token distinto. Si el
 *    backend responde 403 CSRF_INVALIDO se reintenta UNA sola vez.
 *  - Las contraseñas solo viajan en el cuerpo del login y no se registran.
 */

const MESSAGES: Record<AuthErrorCode, string> = {
  INVALID_CREDENTIALS: 'Usuario o contraseña incorrectos.',
  CSRF_INVALID:
    'No se pudo validar la solicitud. Recarga la página e inténtalo de nuevo.',
  NETWORK: 'No se pudo conectar con el servidor.',
  SERVER: 'El servidor respondió con un error. Inténtalo más tarde.',
  UNKNOWN: 'Ocurrió un error inesperado.',
};

function ok<T>(value: T): { ok: true; value: T } {
  return { ok: true, value };
}

function fail(code: AuthErrorCode): { ok: false; error: AuthError } {
  return { ok: false, error: { code, message: MESSAGES[code] } };
}

/** Lee el cuerpo como JSON; devuelve `undefined` si no es JSON válido. */
async function readJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return undefined;
  }
}

/** Indica si el cuerpo trae `{ "error": <code> }`. */
function hasErrorCode(body: unknown, code: string): boolean {
  return (
    typeof body === 'object' &&
    body !== null &&
    'error' in body &&
    body.error === code
  );
}

/**
 * Convierte la respuesta del backend (`id`, `nombre`, `username`, `rol`) en
 * un AuthenticatedUser. Devuelve `undefined` si la forma no es la esperada
 * o si el rol no es uno de los conocidos.
 */
function toUser(payload: unknown): AuthenticatedUser | undefined {
  if (typeof payload !== 'object' || payload === null) return undefined;
  const { id, nombre, username, rol } = payload as Record<string, unknown>;
  if (
    typeof id !== 'number' ||
    typeof nombre !== 'string' ||
    typeof username !== 'string' ||
    !isUserRole(rol)
  ) {
    return undefined;
  }
  return { id, name: nombre, username, role: rol };
}

/**
 * Clasifica una respuesta no exitosa que no se trató antes.
 * Un error 5xx sin cuerpo JSON se toma como backend no disponible.
 * VERIFICAR con el backend apagado: se asume que el proxy de Vite responde
 * así cuando no hay nadie escuchando en el puerto 8080.
 */
function classifyFailure(status: number, body: unknown): AuthErrorCode {
  if (status >= 500 && body === undefined) return 'NETWORK';
  return 'SERVER';
}

type PostResult =
  | { ok: true; response: Response }
  | { ok: false; code: AuthErrorCode };

/** Un intento de POST: pide un token CSRF nuevo y lo envía en la cabecera. */
async function postOnce(url: string, body?: URLSearchParams): Promise<PostResult> {
  const csrf = await fetchCsrfToken();
  if (!csrf.ok) {
    return { ok: false, code: csrf.kind === 'network' ? 'NETWORK' : 'SERVER' };
  }

  const headers: Record<string, string> = {
    Accept: 'application/json',
    [csrf.value.headerName]: csrf.value.token,
  };
  if (body) {
    headers['Content-Type'] = 'application/x-www-form-urlencoded';
  }

  try {
    const response = await fetch(url, {
      method: 'POST',
      credentials: 'same-origin',
      cache: 'no-store',
      headers,
      body,
    });
    return { ok: true, response };
  } catch {
    return { ok: false, code: 'NETWORK' };
  }
}

/** Indica si la respuesta es el 403 de CSRF ausente o inválido. */
async function isCsrfRejection(response: Response): Promise<boolean> {
  if (response.status !== 403) return false;
  return hasErrorCode(await readJson(response.clone()), 'CSRF_INVALIDO');
}

/** POST con CSRF; ante CSRF_INVALIDO reintenta una sola vez con otro token. */
async function postWithCsrf(
  url: string,
  body?: URLSearchParams,
): Promise<PostResult> {
  const first = await postOnce(url, body);
  if (!first.ok || !(await isCsrfRejection(first.response))) return first;

  const second = await postOnce(url, body);
  if (!second.ok) return second;
  if (await isCsrfRejection(second.response)) {
    return { ok: false, code: 'CSRF_INVALID' };
  }
  return second;
}

async function getCurrentUser(): Promise<AuthResult<AuthenticatedUser | null>> {
  let response: Response;
  try {
    response = await fetch(AUTH_ENDPOINTS.me, {
      credentials: 'same-origin',
      cache: 'no-store',
      headers: { Accept: 'application/json' },
    });
  } catch {
    return fail('NETWORK');
  }

  // 401 = no hay sesión: no es un error.
  if (response.status === 401) return ok(null);

  const body = await readJson(response);
  if (!response.ok) return fail(classifyFailure(response.status, body));

  const user = toUser(body);
  return user ? ok(user) : fail('SERVER');
}

async function login(
  credentials: LoginCredentials,
): Promise<AuthResult<AuthenticatedUser>> {
  const form = new URLSearchParams({
    username: credentials.username,
    password: credentials.password,
  });

  const sent = await postWithCsrf(AUTH_ENDPOINTS.login, form);
  if (!sent.ok) return fail(sent.code);

  const { response } = sent;
  const body = await readJson(response);

  if (response.status === 401) return fail('INVALID_CREDENTIALS');
  if (!response.ok) return fail(classifyFailure(response.status, body));

  const user = toUser(body);
  return user ? ok(user) : fail('SERVER');
}

async function logout(): Promise<AuthResult<void>> {
  const sent = await postWithCsrf(AUTH_ENDPOINTS.logout);
  if (!sent.ok) return fail(sent.code);

  const { response } = sent;
  // 204 es lo esperado. Un 401 significa que la sesión ya no existía, así que
  // el resultado buscado (no tener sesión) se cumple.
  if (response.ok || response.status === 401) return ok(undefined);

  return fail(classifyFailure(response.status, await readJson(response)));
}

export const httpAuthService: AuthService = { getCurrentUser, login, logout };