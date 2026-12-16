import type {
  ComponentPropsWithRef,
  MouseEvent,
  ReactNode,
} from 'react'
import { Spinner } from './Spinner.tsx'
import styles from './Button.module.css'

type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger'
type ButtonSize = 'sm' | 'md' | 'lg'

interface ButtonProps extends Omit<ComponentPropsWithRef<'button'>, 'children'> {
  /** Aspecto visual. */
  variant?: ButtonVariant
  /** Tamaño: sm (32 px), md (40 px) o lg (48 px). */
  size?: ButtonSize
  /** Muestra un indicador y bloquea nuevas pulsaciones sin perder el foco. */
  loading?: boolean
  /** Ocupa todo el ancho disponible. */
  fullWidth?: boolean
  /** Icono antes del texto, por ejemplo <Plus size={16} /> de lucide-react. */
  iconStart?: ReactNode
  /** Icono después del texto. */
  iconEnd?: ReactNode
  children?: ReactNode
}

/**
 * Botón base de NEXUM UNILAB.
 *
 * - Es un <button> real, con type="button" por defecto para que no envíe
 *   formularios por accidente. Para enviar, usa type="submit".
 * - Un botón que solo contiene un icono necesita `aria-label`.
 * - Mientras `loading` es true: expone aria-busy, ignora los clics y evita
 *   el envío del formulario. No usa `disabled`, para no perder el foco del
 *   teclado. El anuncio del resultado (éxito o error) debe hacerlo el
 *   contenedor, por ejemplo con un mensaje aria-live.
 */
export function Button({
  variant = 'primary',
  size = 'md',
  loading = false,
  fullWidth = false,
  iconStart,
  iconEnd,
  type = 'button',
  className,
  onClick,
  children,
  ...rest
}: ButtonProps) {
  const hasIcon = Boolean(iconStart) || Boolean(iconEnd) || loading
  const isIconOnly = !children && hasIcon

  if (
    import.meta.env.DEV &&
    isIconOnly &&
    !rest['aria-label'] &&
    !rest['aria-labelledby']
  ) {
    console.warn(
      'Button: un botón que solo contiene un icono necesita aria-label.',
    )
  }

  const classes = [
    styles.button,
    styles[size],
    styles[variant],
    fullWidth ? styles.fullWidth : '',
    isIconOnly ? styles.iconOnly : '',
    className ?? '',
  ]
    .filter(Boolean)
    .join(' ')

  const handleClick = (event: MouseEvent<HTMLButtonElement>) => {
    if (loading) {
      // Evita el clic y también el envío si el botón es type="submit".
      event.preventDefault()
      return
    }
    onClick?.(event)
  }

  const startContent = loading ? (
    <Spinner size="sm" tone="current" label={null} />
  ) : iconStart ? (
    <span className={styles.icon} aria-hidden="true">
      {iconStart}
    </span>
  ) : null

  return (
    <button
      {...rest}
      {...(loading ? { 'aria-busy': true, 'aria-disabled': true } : {})}
      type={type}
      className={classes}
      onClick={handleClick}
    >
      {startContent}
      {children}
      {iconEnd ? (
        <span className={styles.icon} aria-hidden="true">
          {iconEnd}
        </span>
      ) : null}
    </button>
  )
}