
import { useState } from 'react';
import { LogOut } from 'lucide-react';
import { NavLink, Outlet } from 'react-router-dom';
import { Logo } from '../components/brand/Logo';
import { Button } from '../components/ui/Button';
import { ROLE_LABELS } from '../features/auth/roleLabels';
import { useAuth } from '../features/auth/useAuth';
import type { UserRole } from '../types/auth';
import styles from './AppLayout.module.css';

interface NavItem {
  to: string;
  label: string;
  roles: readonly UserRole[];
}

const NAV_ITEMS: readonly NavItem[] = [
  { to: '/panel', label: 'Panel', roles: ['SOLICITANTE', 'LABORATORISTA'] },
  { to: '/catalogo', label: 'Catálogo', roles: ['SOLICITANTE', 'LABORATORISTA'] },
  { to: '/solicitudes', label: 'Solicitudes', roles: ['SOLICITANTE', 'LABORATORISTA'] },
];

function linkClass({ isActive }: { isActive: boolean }) {
  return isActive ? `${styles.link} ${styles.linkActive}` : styles.link;
}

export function AppLayout() {
  const { user, logout } = useAuth();
  const [loggingOut, setLoggingOut] = useState(false);
  const [logoutError, setLogoutError] = useState<string | null>(null);

  const items = user
    ? NAV_ITEMS.filter((item) => item.roles.includes(user.role))
    : [];

  async function handleLogout() {
    setLoggingOut(true);
    setLogoutError(null);
    const result = await logout();

    if (!result.ok) {
      setLogoutError(result.error.message);
      setLoggingOut(false);
    }
  }

  return (
    <div className={styles.layout}>
      <a className={styles.skipLink} href="#contenido">
        Saltar al contenido
      </a>

      <header className={styles.header}>
        <div className={styles.headerInner}>
          <Logo size={32} showWordmark />

          <nav className={styles.nav} aria-label="Principal">
            {items.map((item) => (
              <NavLink key={item.to} to={item.to} className={linkClass}>
                {item.label}
              </NavLink>
            ))}
          </nav>

          <div className={styles.user}>
            {user && (
              <div className={styles.userInfo}>
                <span className={styles.userName}>{user.name}</span>
                <span className={styles.userRole}>
                  {ROLE_LABELS[user.role]}
                </span>
              </div>
            )}

            <Button
              variant="secondary"
              size="sm"
              iconStart={<LogOut size={16} aria-hidden="true" />}
              loading={loggingOut}
              onClick={() => void handleLogout()}
            >
              Cerrar sesión
            </Button>
          </div>
        </div>

        {logoutError && (
          <p className={styles.error} role="alert">
            {logoutError}
          </p>
        )}
      </header>

      <main className={styles.main} id="contenido" tabIndex={-1}>
        <Outlet />
      </main>
    </div>
  );
}
