import type { EstadoSolicitud, EstadoUnidad } from '../types/domain';

/** Color semántico de una insignia de estado. */
export type Tone = 'ok' | 'warn' | 'danger' | 'info' | 'muted';

export const ESTADO_UNIDAD_LABEL: Record<EstadoUnidad, string> = {
  ACTIVA: 'Activa',
  FUERA_DE_SERVICIO: 'Fuera de servicio',
};

export const ESTADO_UNIDAD_TONE: Record<EstadoUnidad, Tone> = {
  ACTIVA: 'ok',
  FUERA_DE_SERVICIO: 'muted',
};

export const ESTADO_SOLICITUD_LABEL: Record<EstadoSolicitud, string> = {
  PENDIENTE: 'Pendiente',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
  CANCELADA: 'Cancelada',
  ENTREGADA: 'Entregada',
  DEVUELTA: 'Devuelta',
};

export const ESTADO_SOLICITUD_TONE: Record<EstadoSolicitud, Tone> = {
  PENDIENTE: 'warn',
  APROBADA: 'info',
  RECHAZADA: 'danger',
  CANCELADA: 'muted',
  ENTREGADA: 'info',
  DEVUELTA: 'ok',
};

/** "2026-12-20T08:00:00" -> fecha y hora local legible, sin convertir zonas. */
export function formatDateTime(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString('es-EC', { dateStyle: 'short', timeStyle: 'short' });
}