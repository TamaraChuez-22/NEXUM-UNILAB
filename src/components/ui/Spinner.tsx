import styles from './Spinner.module.css'

type SpinnerSize = 'sm' | 'md' | 'lg'
type SpinnerTone = 'accent' | 'current'

interface SpinnerProps {
  /** Tamaño: sm (16 px), md (24 px) o lg (40 px). */
  size?: SpinnerSize
  /**
   * "accent": cian de la marca.
   * "current": hereda el color del texto del contenedor (útil dentro de botones).
   */
  tone?: SpinnerTone
  /**
   * Texto que anuncian los lectores de pantalla.
   * Pasa `null` para que sea puramente decorativo, por ejemplo cuando el
   * componente que lo contiene ya comunica el estado de carga por su cuenta.
   */
  label?: string | null
  className?: string
}

export function Spinner({
  size = 'md',
  tone = 'accent',
  label = 'Cargando…',
  className,
}: SpinnerProps) {
  const ringClasses = [
    styles.spinner,
    styles[size],
    tone === 'current' ? styles.toneCurrent : '',
  ]
    .filter(Boolean)
    .join(' ')

  // Modo decorativo: sin texto, oculto para lectores de pantalla.
  if (label === null) {
    return (
      <span
        className={[ringClasses, className ?? ''].filter(Boolean).join(' ')}
        aria-hidden="true"
      />
    )
  }

  // Modo con etiqueta: región de estado que anuncia el texto.
  return (
    <span
      role="status"
      className={className}
      style={{ position: 'relative', display: 'inline-flex' }}
    >
      <span className={ringClasses} aria-hidden="true" />
      <span className={styles.visuallyHidden}>{label}</span>
    </span>
  )
}