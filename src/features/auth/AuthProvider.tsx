import { useCallback, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import type { AuthService } from '../../services/contracts/AuthService';
import type {
  AuthenticatedUser,
  AuthStatus,
  LoginCredentials,
} from '../../types/auth';
import { AuthContext } from './AuthContext';
import type { AuthContextValue } from './AuthContext';

interface AuthProviderProps {
  /** Implementación del puerto de autenticación (se conecta en main.tsx). */
  service: AuthService;
  children: ReactNode;
}

interface Session {
  status: AuthStatus;
  user: AuthenticatedUser | null;
}

const CHECKING: Session = { status: 'checking', user: null };
const UNAUTHENTICATED: Session = { status: 'unauthenticated', user: null };

/**
 * Mantiene en memoria quién tiene sesión. La sesión real vive en el servidor
 * (cookie HttpOnly): aquí no se guarda nada en el navegador.
 */
export function AuthProvider({ service, children }: AuthProviderProps) {
  const [session, setSession] = useState<Session>(CHECKING);

  // Al abrir la aplicación, consulta si ya hay una sesión activa.
  useEffect(() => {
    let cancelled = false;

    async function checkSession() {
      let next: Session = UNAUTHENTICATED;
      try {
        const result = await service.getCurrentUser();
        if (result.ok && result.value !== null) {
          next = { status: 'authenticated', user: result.value };
        }
      } catch {
        // Un fallo inesperado se trata como "sin sesión"; nunca se simula una.
      }
      if (cancelled) return;
      // Si mientras tanto la persona ya inició sesión, no se pisa ese estado.
      setSession((current) => (current.status === 'checking' ? next : current));
    }

    void checkSession();

    return () => {
      cancelled = true;
    };
  }, [service]);

  const login = useCallback(
    async (credentials: LoginCredentials) => {
      const result = await service.login(credentials);
      if (result.ok) {
        setSession({ status: 'authenticated', user: result.value });
      }
      return result;
    },
    [service],
  );

  const logout = useCallback(async () => {
    const result = await service.logout();
    // Si el cierre falla, la sesión sigue abierta en el servidor: no se cambia.
    if (result.ok) {
      setSession(UNAUTHENTICATED);
    }
    return result;
  }, [service]);

  const value = useMemo<AuthContextValue>(
    () => ({ status: session.status, user: session.user, login, logout }),
    [session, login, logout],
  );

  return <AuthContext value={value}>{children}</AuthContext>;
}