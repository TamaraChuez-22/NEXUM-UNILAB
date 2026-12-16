import type { UserRole } from '../../types/auth';

/** Nombre de cada rol tal como se muestra en pantalla. */
export const ROLE_LABELS: Record<UserRole, string> = {
  SOLICITANTE: 'Solicitante',
  LABORATORISTA: 'Laboratorista',
};