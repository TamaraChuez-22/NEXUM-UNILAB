import { REQUEST_ENDPOINTS, UNIT_ENDPOINTS } from '../../config/endpoints';
import { ESTADOS_SOLICITUD, ESTADOS_UNIDAD } from '../../types/domain';
import type {
  AccionSolicitud,
  EdicionUnidad,
  FiltroSolicitudes,
  NuevaSolicitud,
  NuevaUnidad,
  Solicitud,
  Unidad,
} from '../../types/domain';
import { apiRequest } from './apiClient';

/** Funciones de la API de unidades y solicitudes (contrato de Jean Pierre). */

// ---------- Validación de respuestas ----------

function fail(): never {
  throw new Error('Respuesta inesperada');
}

function parseUnidad(data: unknown): Unidad {
  if (typeof data !== 'object' || data === null) return fail();
  const { id, codigo, nombre, descripcion, estado } = data as Record<
    string,
    unknown
  >;
  if (
    typeof id !== 'number' ||
    typeof codigo !== 'string' ||
    typeof nombre !== 'string' ||
    (descripcion != null && typeof descripcion !== 'string') ||
    !(ESTADOS_UNIDAD as readonly unknown[]).includes(estado)
  ) {
    return fail();
  }
  return {
    id,
    codigo,
    nombre,
    descripcion: descripcion ?? null,
    estado: estado as Unidad['estado'],
  };
}

function parseSolicitud(data: unknown): Solicitud {
  if (typeof data !== 'object' || data === null) return fail();
  const { id, unidadId, solicitanteId, inicio, fin, motivo, estado } =
    data as Record<string, unknown>;
  if (
    typeof id !== 'number' ||
    typeof unidadId !== 'number' ||
    typeof solicitanteId !== 'number' ||
    typeof inicio !== 'string' ||
    typeof fin !== 'string' ||
    (motivo != null && typeof motivo !== 'string') ||
    !(ESTADOS_SOLICITUD as readonly unknown[]).includes(estado)
  ) {
    return fail();
  }
  return {
    id,
    unidadId,
    solicitanteId,
    inicio,
    fin,
    motivo: motivo ?? null,
    estado: estado as Solicitud['estado'],
  };
}

function parseList<T>(parseOne: (item: unknown) => T) {
  return (data: unknown): T[] => {
    if (!Array.isArray(data)) return fail();
    return data.map(parseOne);
  };
}

function parseDisponibilidad(data: unknown): boolean {
  if (typeof data === 'object' && data !== null && 'disponible' in data) {
    const { disponible } = data as { disponible: unknown };
    if (typeof disponible === 'boolean') return disponible;
  }
  return fail();
}

/** Para respuestas de escritura: si el cuerpo es una entidad válida se usa; si no, se ignora. */
function parseOptional<T>(parseOne: (item: unknown) => T) {
  return (data: unknown): T | undefined =>
    data === undefined || data === null ? undefined : parseOne(data);
}

// ---------- Unidades ----------

export const unitsApi = {
  list: () =>
    apiRequest('GET', UNIT_ENDPOINTS.list, { parse: parseList(parseUnidad) }),

  create: (data: NuevaUnidad) =>
    apiRequest('POST', UNIT_ENDPOINTS.list, {
      body: data,
      parse: parseOptional(parseUnidad),
    }),

  update: (id: number, data: EdicionUnidad) =>
    apiRequest('PUT', UNIT_ENDPOINTS.one(id), {
      body: data,
      parse: parseOptional(parseUnidad),
    }),

  activate: (id: number) =>
    apiRequest('PATCH', UNIT_ENDPOINTS.activate(id), {
      parse: parseOptional(parseUnidad),
    }),

  deactivate: (id: number) =>
    apiRequest('PATCH', UNIT_ENDPOINTS.deactivate(id), {
      parse: parseOptional(parseUnidad),
    }),

  /** Fechas en formato 2026-12-20T08:00. Devuelve true si la unidad está disponible. */
  availability: (id: number, inicio: string, fin: string) =>
    apiRequest('GET', UNIT_ENDPOINTS.availability(id), {
      query: { inicio, fin },
      parse: parseDisponibilidad,
    }),
};

// ---------- Solicitudes ----------

export const requestsApi = {
  /** El solicitante sale de la sesión: no se envía. */
  create: (data: NuevaSolicitud) =>
    apiRequest('POST', REQUEST_ENDPOINTS.list, {
      body: data,
      parse: parseOptional(parseSolicitud),
    }),

  /** Solicitudes de la persona con sesión (SOLICITANTE). */
  mine: () =>
    apiRequest('GET', REQUEST_ENDPOINTS.mine, {
      parse: parseList(parseSolicitud),
    }),

  /** Listado global con filtros opcionales (LABORATORISTA). */
  all: (filter: FiltroSolicitudes = {}) =>
    apiRequest('GET', REQUEST_ENDPOINTS.list, {
      query: { ...filter },
      parse: parseList(parseSolicitud),
    }),

  /** aprobar, rechazar, entregar, devolver (LABORATORISTA) o cancelar (SOLICITANTE). */
  act: (id: number, action: AccionSolicitud) =>
    apiRequest('PATCH', REQUEST_ENDPOINTS.action(id, action), {
      parse: parseOptional(parseSolicitud),
    }),
};