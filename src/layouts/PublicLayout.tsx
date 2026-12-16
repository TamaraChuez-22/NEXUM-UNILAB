import { Outlet } from 'react-router-dom';
import { CinematicBackground } from '../components/background/CinematicBackground';
import styles from './PublicLayout.module.css';

/**
 * Marco de las páginas públicas (bienvenida y login).
 *
 * - Dibuja el fondo cinematográfico detrás de todo.
 * - Ofrece el enlace "Saltar al contenido" para usuarios de teclado.
 * - Renderiza la página activa de la ruta dentro de <main> mediante <Outlet />.
 *
 * No incluye encabezado, logo ni pie de página: cada página gestiona su
 * propia identidad visual.
 */
export function PublicLayout() {
  return (
    <div className={styles.layout}>
      <a className={styles.skipLink} href="#contenido">
        Saltar al contenido
      </a>

      <CinematicBackground />

      <main className={styles.main} id="contenido" tabIndex={-1}>
        <Outlet />
      </main>
    </div>
  );
}