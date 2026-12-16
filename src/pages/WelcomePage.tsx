import { useNavigate } from 'react-router-dom';
import { Logo } from '../components/brand/Logo';
import { Button } from '../components/ui/Button';
import styles from './WelcomePage.module.css';

/**
 * Pantalla de bienvenida (ruta pública).
 * El fondo cinematográfico lo aporta PublicLayout; esta página solo muestra
 * la identidad, el mensaje y el acceso al sistema.
 */
export function WelcomePage() {
  const navigate = useNavigate();

  return (
    <section className={styles.page} aria-labelledby="welcome-title">
      <div className={styles.card}>
        <Logo size={56} showWordmark glow />

        <div className={styles.copy}>
          <h1 id="welcome-title" className={styles.title}>
            La tecnología que necesitas, cuando la necesitas.
          </h1>
          <p className={styles.description}>
            NEXUM UNILAB es el sistema universitario para el préstamo y la
            reserva de equipos tecnológicos.
          </p>
        </div>

        <div className={styles.actions}>
          <Button size="lg" fullWidth onClick={() => navigate('/login')}>
            Ingresar al sistema
          </Button>
        </div>
      </div>
    </section>
  );
}