import { useId } from 'react'
import type { ComponentPropsWithRef, ReactNode } from 'react'
import { CircleAlert } from 'lucide-react'
import styles from './Input.module.css'

interface InputProps extends ComponentPropsWithRef<'input'> {
  /** Etiqueta visible. Obligatoria: un placeholder no sustituye a una etiqueta. */
  label: string
  /** Texto de ayuda bajo el campo. */
  hint?: string
  /** Mensaje de error. Si existe, el campo se marca como inválido. */
  error?: string
  /** Icono a la izquierda, por ejemplo <User size={18} /> de lucide-react. */
  iconStart?: ReactNode
  /** Contenido a la derecha dentro del campo (por ejemplo, un botón). */
  endSlot?: ReactNode
}

export function Input({
  label,
  hint,
  error,
  iconStart,
  endSlot,
  id,
  className,
  required,
  disabled,
  type = 'text',
  'aria-describedby': ariaDescribedBy,
  ...rest
}: InputProps) {
  const autoId = useId()
  const inputId = id ?? `input-${autoId}`
  const hintId = `${inputId}-hint`
  const errorId = `${inputId}-error`

  const describedBy =
    [ariaDescribedBy, hint ? hintId : '', error ? errorId : '']
      .filter(Boolean)
      .join(' ') || undefined

  const controlClasses = [
    styles.control,
    error ? styles.invalid : '',
    disabled ? styles.disabled : '',
    endSlot ? styles.hasEnd : '',
  ]
    .filter(Boolean)
    .join(' ')

  return (
    <div className={[styles.field, className ?? ''].filter(Boolean).join(' ')}>
      <label className={styles.label} htmlFor={inputId}>
        {label}
        {required ? (
          <span className={styles.required} aria-hidden="true">
            *
          </span>
        ) : null}
      </label>

      <div className={controlClasses}>
        {iconStart ? (
          <span className={styles.iconStart} aria-hidden="true">
            {iconStart}
          </span>
        ) : null}

        <input
          {...rest}
          id={inputId}
          type={type}
          className={styles.input}
          required={required}
          disabled={disabled}
          aria-invalid={error ? true : undefined}
          aria-describedby={describedBy}
        />

        {endSlot ? <span className={styles.slotEnd}>{endSlot}</span> : null}
      </div>

      {hint ? (
        <p id={hintId} className={styles.hint}>
          {hint}
        </p>
      ) : null}

      {error ? (
        <p id={errorId} className={styles.error} role="alert">
          <CircleAlert className={styles.errorIcon} size={14} aria-hidden="true" />
          <span>{error}</span>
        </p>
      ) : null}
    </div>
  )
}