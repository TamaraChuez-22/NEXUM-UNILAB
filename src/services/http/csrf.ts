import { AUTH_ENDPOINTS } from '../../config/endpoints';

/** Token CSRF y nombre de la cabecera donde debe enviarse. */
export interface CsrfToken {
  headerName: string;
  token: string;
}

/**
 * Resultado de pedir un token CSRF.
 *  - 'network': no se pudo hablar con el backend (apagado, proxy sin destino).
 *  - 'server': el backend respondió, pero no con lo esperado.
 */
export type CsrfResult =
  | { ok: true; value: CsrfToken }
  | { ok: false; kind: 'network' | 'server' };

function isCsrfPayload(value: unknown): value is CsrfToken {
  return (
    typeof value === 'object' &&
    value !== null &&
    'headerName' in value &&
    'token' in value &&
    typeof value.headerName === 'string' &&
    typeof value.token === 'string'
  );
}

/** Lee el cuerpo como JSON; devuelve `undefined` si no es JSON válido. */
async function readJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return undefined;
  }
}

/**
 * Pide un token CSRF nuevo (`GET /api/auth/csrf`).
 *
 * El token no se guarda: ni en localStorage, ni en sessionStorage, ni en una
 * variable del módulo. Cada operación que modifica datos pide el suyo, y
 * se pide otro después del login y del logout.
 *
 * VERIFICAR con el backend apagado: se asume que el proxy de Vite responde
 * con un error HTTP sin cuerpo JSON; en ese caso se clasifica como 'network'.
 */
export async function fetchCsrfToken(): Promise<CsrfResult> {
  let response: Response;
  try {
    response = await fetch(AUTH_ENDPOINTS.csrf, {
      credentials: 'same-origin',
      cache: 'no-store',
      headers: { Accept: 'application/json' },
    });
  } catch {
    return { ok: false, kind: 'network' };
  }

  const body = await readJson(response);

  if (!response.ok) {
    // Sin cuerpo JSON: lo más probable es que el backend no esté disponible.
    return { ok: false, kind: body === undefined ? 'network' : 'server' };
  }

  if (!isCsrfPayload(body)) {
    return { ok: false, kind: 'server' };
  }

  return { ok: true, value: { headerName: body.headerName, token: body.token } };
}