/**
 * Tipos del dominio tal como los entrega el backend (contrato confirmado por
 * Jean Pierre el 15-dic-2026). Las fechas viajan como "2026-12-20T08:00".
 */

export const ESTADOS_UNIDAD = ['ACTIVA', 'FUERA_DE_SERVICIO'] as const;
export type EstadoUnidad = (typeof ESTADOS_UNIDAD)[number];

export const ESTADOS_SOLICITUD = [
  'PENDIENTE',
  'APROBADA',
  'RECHAZADA',
  'CANCELADA',
  'ENTREGADA',
  'DEVUELTA',
] as const;
export type EstadoSolicitud = (typeof ESTADOS_SOLICITUD)[number];

export interface Unidad {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string | null;
  estado: EstadoUnidad;
}

export interface Solicitud {
  id: number;
  unidadId: number;
  solicitanteId: number;
  inicio: string;
  fin: string;
  motivo: string | null;
  estado: EstadoSolicitud;
}

/** Alta de unidad: el código no se podrá editar después. */
export interface NuevaUnidad {
  codigo: string;
  nombre: string;
  descripcion: string;
}

/** Edición de unidad: el código NO se envía. */
export interface EdicionUnidad {
  nombre: string;
  descripcion: string;
}

/** El solicitante NO se envía: el servidor lo toma de la sesión. */
export interface NuevaSolicitud {
  unidadId: number;
  inicio: string;
  fin: string;
  motivo: string;
}

/** Filtros del listado global (solo LABORATORISTA). */
export interface FiltroSolicitudes {
  estado?: EstadoSolicitud;
  unidadId?: number;
  solicitanteId?: number;
  desde?: string;
  hasta?: string;
}

/** Acciones sobre una solicitud (rutas PATCH /api/solicitudes/{id}/<acción>). */
export type AccionSolicitud =
  | 'aprobar'
  | 'rechazar'
  | 'entregar'
  | 'devolver'
  | 'cancelar';