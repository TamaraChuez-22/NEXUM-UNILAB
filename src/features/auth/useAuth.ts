import { useContext } from 'react';
import { AuthContext } from './AuthContext';
import type { AuthContextValue } from './AuthContext';

/**
 * Acceso al estado de autenticación y a las acciones de login y logout.
 * Debe usarse dentro de un <AuthProvider>.
 */
export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);

  if (context === null) {
    throw new Error('useAuth debe usarse dentro de un <AuthProvider>.');
  }

  return context;
}