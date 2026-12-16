/**
 * Rutas del backend, centralizadas en un solo lugar.
 *
 * Son relativas a propósito: en desarrollo las atiende el proxy de Vite
 * (vite.config.ts) hacia http://localhost:8080, de modo que frontend y
 * backend comparten origen y la cookie de sesión y el CSRF funcionan sin CORS.
 *
 * Confirmadas por Jean Pierre (documento del PR #12 y su mensaje del 15-dic).
 */
export const AUTH_ENDPOINTS = {
  csrf: '/api/auth/csrf',
  login: '/api/auth/login',
  me: '/api/auth/me',
  logout: '/api/auth/logout',
} as const;

export const UNIT_ENDPOINTS = {
  list: '/api/unidades',
  one: (id: number) => `/api/unidades/${id}`,
  activate: (id: number) => `/api/unidades/${id}/activar`,
  deactivate: (id: number) => `/api/unidades/${id}/desactivar`,
  availability: (id: number) => `/api/unidades/${id}/disponibilidad`,
} as const;

export const REQUEST_ENDPOINTS = {
  list: '/api/solicitudes',
  mine: '/api/solicitudes/mias',
  action: (id: number, action: string) => `/api/solicitudes/${id}/${action}`,
} as const;