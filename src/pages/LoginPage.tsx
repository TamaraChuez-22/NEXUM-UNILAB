import { useState } from 'react';
import type { ChangeEvent, FormEvent } from 'react';
import { CircleAlert, User } from 'lucide-react';
import { Navigate, useNavigate } from 'react-router-dom';
import { Logo } from '../components/brand/Logo';
import { Button } from '../components/ui/Button';
import { Input } from '../components/ui/Input';
import { PasswordField } from '../components/ui/PasswordField';
import { useAuth } from '../features/auth/useAuth';
import type { AuthError } from '../types/auth';
import styles from './LoginPage.module.css';

/**
 * PENDIENTE: ruta a la que se va tras iniciar sesión. Todavía no existe;
 * se definirá al crear el panel de la aplicación.
 */
const POST_LOGIN_PATH = '/panel';

interface FieldErrors {
  username?: string;
  password?: string;
}

/**
 * Pantalla de inicio de sesión (ruta pública). Usa la sesión real del
 * servidor a través de useAuth; no existe registro ni sesión simulada.
 */
export function LoginPage() {
  const { status, login } = useAuth();
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [submitError, setSubmitError] = useState<AuthError | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // Si ya hay sesión (o se acaba de iniciar), no se muestra el formulario.
  if (status === 'authenticated') {
    return <Navigate to={POST_LOGIN_PATH} replace />;
  }

  function handleUsernameChange(event: ChangeEvent<HTMLInputElement>) {
    setUsername(event.target.value);
    setFieldErrors((current) => ({ ...current, username: undefined }));
  }

  function handlePasswordChange(event: ChangeEvent<HTMLInputElement>) {
    setPassword(event.target.value);
    setFieldErrors((current) => ({ ...current, password: undefined }));
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;

    const cleanUsername = username.trim();
    const errors: FieldErrors = {};
    if (!cleanUsername) errors.username = 'Ingresa tu usuario.';
    if (!password) errors.password = 'Ingresa tu contraseña.';

    setFieldErrors(errors);
    setSubmitError(null);
    if (errors.username || errors.password) return;

    setSubmitting(true);
    const result = await login({ username: cleanUsername, password });

    // Si funciona, AuthProvider cambia el estado y se redirige solo.
    if (!result.ok) {
      setSubmitError(result.error);
      setPassword('');
      setSubmitting(false);
    }
  }

  return (
    <section className={styles.page} aria-labelledby="login-title">
      <div className={styles.card}>
        <div className={styles.header}>
          <Logo size={44} showWordmark />
          <div>
            <h1 id="login-title" className={styles.title}>
              Iniciar sesión
            </h1>
            <p className={styles.subtitle}>
              Ingresa con tu cuenta para continuar.
            </p>
          </div>
        </div>

        <form
          className={styles.form}
          noValidate
          onSubmit={(event) => {
            void handleSubmit(event);
          }}
        >
          <div className={styles.fields}>
            <Input
              label="Usuario"
              name="username"
              autoComplete="username"
              autoCapitalize="none"
              spellCheck={false}
              required
              readOnly={submitting}
              iconStart={<User size={18} />}
              value={username}
              onChange={handleUsernameChange}
              error={fieldErrors.username}
            />
            <PasswordField
              name="password"
              required
              readOnly={submitting}
              value={password}
              onChange={handlePasswordChange}
              error={fieldErrors.password}
            />
          </div>

          {submitError && (
            <div className={styles.alert} role="alert">
              <CircleAlert
                className={styles.alertIcon}
                size={18}
                aria-hidden="true"
              />
              <span>{submitError.message}</span>
            </div>
          )}

          <div className={styles.actions}>
            <Button type="submit" size="lg" fullWidth loading={submitting}>
              Ingresar
            </Button>
            <Button
              type="button"
              variant="ghost"
              fullWidth
              onClick={() => navigate('/')}
            >
              Volver al inicio
            </Button>
          </div>
        </form>
      </div>
    </section>
  );
}