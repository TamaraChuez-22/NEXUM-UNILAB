import { createContext } from 'react';
import type { AuthResult } from '../../services/contracts/AuthService';
import type {
  AuthenticatedUser,
  AuthStatus,
  LoginCredentials,
} from '../../types/auth';

/**
 * Lo que el contexto de autenticación ofrece a la aplicación.
 * La sesión vive en el servidor (cookie HttpOnly); aquí solo se refleja
 * quién es el usuario. Nada de esto se guarda en el navegador.
 */
export interface AuthContextValue {
  /** 'checking' mientras se consulta la sesión al abrir la aplicación. */
  status: AuthStatus;
  /** Usuario con sesión activa, o `null` si no hay. */
  user: AuthenticatedUser | null;
  /** Inicia sesión. Si funciona, el estado pasa a 'authenticated'. */
  login(credentials: LoginCredentials): Promise<AuthResult<AuthenticatedUser>>;
  /** Cierra la sesión. Si falla, el estado no cambia. */
  logout(): Promise<AuthResult<void>>;
}

/** `null` significa "fuera de un AuthProvider"; useAuth lo trata como error. */
export const AuthContext = createContext<AuthContextValue | null>(null);