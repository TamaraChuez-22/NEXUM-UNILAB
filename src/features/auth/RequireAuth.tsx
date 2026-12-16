import { Navigate, Outlet } from 'react-router-dom';
import { Spinner } from '../../components/ui/Spinner';
import type { UserRole } from '../../types/auth';
import { useAuth } from './useAuth';
import styles from './RequireAuth.module.css';

interface RequireAuthProps {
  /** Si se indica, solo estos roles pueden entrar a las rutas hijas. */
  allowedRoles?: readonly UserRole[];
}

/**
 * Protege un grupo de rutas: exige sesión y, opcionalmente, un rol.
 *
 * Esto mejora la experiencia (redirige y evita pantallas inútiles), pero NO es
 * seguridad: la autorización real la aplica siempre el backend con 401 y 403.
 */
export function RequireAuth({ allowedRoles }: RequireAuthProps) {
  const { status, user } = useAuth();

  if (status === 'checking') {
    return (
      <div className={styles.loading}>
        <Spinner size="lg" label="Comprobando sesión…" />
      </div>
    );
  }

  if (status !== 'authenticated' || user === null) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to="/403" replace />;
  }

  return <Outlet />;
}