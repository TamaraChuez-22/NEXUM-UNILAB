import { fetchCsrfToken } from './csrf';

/**
 * Cliente HTTP genérico para el resto de la API (unidades y solicitudes).
 *
 *  - Rutas relativas y `credentials: 'same-origin'` (proxy de Vite).
 *  - Toda petición que no es GET pide antes un token CSRF y lo envía en la
 *    cabecera indicada por el backend. Ante 403 CSRF_INVALIDO reintenta una vez.
 *  - Nunca lanza excepciones: devuelve `{ ok, value }` o `{ ok, error }`.
 *  - Nada se guarda en el navegador.
 */

export type ApiErrorKind =
  | 'NETWORK'
  | 'UNAUTHENTICATED'
  | 'FORBIDDEN'
  | 'NOT_FOUND'
  | 'CONFLICT'
  | 'VALIDATION'
  | 'SERVER';

export interface ApiError {
  kind: ApiErrorKind;
  status: number;
  /** Mensaje en español, seguro para mostrar. */
  message: string;
}

export type ApiResult<T> =
  | { ok: true; value: T }
  | { ok: false; error: ApiError };

type Method = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';

interface RequestOptions<T> {
  query?: Record<string, string | number | undefined>;
  body?: unknown;
  /** Valida y convierte la respuesta; si lanza un error, se informa como SERVER. */
  parse: (data: unknown) => T;
}

const NETWORK_ERROR: ApiError = {
  kind: 'NETWORK',
  status: 0,
  message: 'No se pudo conectar con el servidor.',
};

async function readJson(response: Response): Promise<unknown> {
  try {
    return await response.json();
  } catch {
    return undefined;
  }
}

function backendMessage(body: unknown): string | undefined {
  if (typeof body === 'object' && body !== null && 'mensaje' in body) {
    const { mensaje } = body as { mensaje: unknown };
    if (typeof mensaje === 'string' && mensaje.trim() !== '') return mensaje;
  }
  return undefined;
}

function hasErrorCode(body: unknown, code: string): boolean {
  return (
    typeof body === 'object' &&
    body !== null &&
    'error' in body &&
    (body as { error: unknown }).error === code
  );
}

function buildUrl(path: string, query: RequestOptions<unknown>['query']): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== '') params.set(key, String(value));
  }
  const text = params.toString();
  return text ? `${path}?${text}` : path;
}

type SendResult =
  | { ok: true; response: Response }
  | { ok: false; error: ApiError };

async function send(method: Method, url: string, body: unknown): Promise<SendResult> {
  const headers: Record<string, string> = { Accept: 'application/json' };

  if (method !== 'GET') {
    const csrf = await fetchCsrfToken();
    if (!csrf.ok) {
      return {
        ok: false,
        error:
          csrf.kind === 'network'
            ? NETWORK_ERROR
            : {
                kind: 'SERVER',
                status: 0,
                message: 'El servidor respondió con un error. Inténtalo más tarde.',
              },
      };
    }
    headers[csrf.value.headerName] = csrf.value.token;
  }

  let payload: string | undefined;
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }

  try {
    const response = await fetch(url, {
      method,
      credentials: 'same-origin',
      cache: 'no-store',
      headers,
      body: payload,
    });
    return { ok: true, response };
  } catch {
    return { ok: false, error: NETWORK_ERROR };
  }
}

async function isCsrfRejection(response: Response): Promise<boolean> {
  if (response.status !== 403) return false;
  return hasErrorCode(await readJson(response.clone()), 'CSRF_INVALIDO');
}

function toError(status: number, body: unknown): ApiError {
  const fromServer = backendMessage(body);
  switch (status) {
    case 400:
      return {
        kind: 'VALIDATION',
        status,
        message: fromServer ?? 'Los datos enviados no son válidos.',
      };
    case 401:
      return {
        kind: 'UNAUTHENTICATED',
        status,
        message: 'Tu sesión expiró. Inicia sesión de nuevo.',
      };
    case 403:
      return {
        kind: 'FORBIDDEN',
        status,
        message: 'No tienes permiso para realizar esta acción.',
      };
    case 404:
      return {
        kind: 'NOT_FOUND',
        status,
        message: fromServer ?? 'No se encontró el recurso solicitado.',
      };
    case 409:
      return {
        kind: 'CONFLICT',
        status,
        message:
          fromServer ?? 'La operación no se puede realizar en el estado actual.',
      };
    default:
      // Un error 5xx sin JSON significa que el backend no está disponible.
      if (status >= 500 && body === undefined) return { ...NETWORK_ERROR, status };
      return {
        kind: 'SERVER',
        status,
        message: 'El servidor respondió con un error. Inténtalo más tarde.',
      };
  }
}

export async function apiRequest<T>(
  method: Method,
  path: string,
  options: RequestOptions<T>,
): Promise<ApiResult<T>> {
  const url = buildUrl(path, options.query);

  let sent = await send(method, url, options.body);
  if (sent.ok && method !== 'GET' && (await isCsrfRejection(sent.response))) {
    sent = await send(method, url, options.body);
  }
  if (!sent.ok) return sent;

  const { response } = sent;
  const body = await readJson(response);

  if (!response.ok) return { ok: false, error: toError(response.status, body) };

  try {
    return { ok: true, value: options.parse(body) };
  } catch {
    return {
      ok: false,
      error: {
        kind: 'SERVER',
        status: response.status,
        message: 'El servidor envió una respuesta inesperada.',
      },
    };
  }
}