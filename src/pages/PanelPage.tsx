import { ROLE_LABELS } from '../features/auth/roleLabels';
import { useAuth } from '../features/auth/useAuth';
import styles from './PanelPage.module.css';

/** Panel inicial de la persona con sesión. Crecerá con las demás secciones. */
export function PanelPage() {
  const { user } = useAuth();

  if (user === null) return null;

  return (
    <section className={styles.page} aria-labelledby="panel-title">
      <h1 id="panel-title" className={styles.title}>
        Hola, {user.name}
      </h1>
      <p className={styles.text}>
        Sesión iniciada como <strong>{user.username}</strong> con perfil{' '}
        {ROLE_LABELS[user.role]}.
      </p>
    </section>
  );
}