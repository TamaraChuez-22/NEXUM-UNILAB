import { useId, type CSSProperties } from 'react'

interface LogoProps {
  /** Ancho y alto del símbolo, en píxeles. */
  size?: number
  /** Muestra el texto "NEXUM UNILAB" junto al símbolo. */
  showWordmark?: boolean
  /** Añade un resplandor cian sutil alrededor del símbolo. */
  glow?: boolean
  /**
   * Nombre accesible del símbolo cuando se usa solo (sin texto).
   * Si se omite, el símbolo se trata como decorativo.
   */
  title?: string
  className?: string
}

/**
 * Símbolo de NEXUM UNILAB: un hexágono (módulo/equipo) que contiene una "N"
 * construida con nodos conectados (red/préstamo). Usa los tokens de color
 * definidos en styles/tokens.css, con valores de respaldo.
 */
export function Logo({
  size = 40,
  showWordmark = false,
  glow = false,
  title,
  className,
}: LogoProps) {
  // useId devuelve caracteres que no conviene usar dentro de url(#...)
  const rawId = useId()
  const gradientId = `nexum-grad-${rawId.replace(/[^a-zA-Z0-9_-]/g, '')}`

  const isLabelled = Boolean(title) && !showWordmark

  const markStyle: CSSProperties | undefined = glow
    ? { filter: 'drop-shadow(0 0 8px var(--accent-glow))' }
    : undefined

  const mark = (
    <svg
      width={size}
      height={size}
      viewBox="0 0 48 48"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      role={isLabelled ? 'img' : undefined}
      aria-label={isLabelled ? title : undefined}
      aria-hidden={isLabelled ? undefined : true}
      focusable="false"
      style={markStyle}
      className={showWordmark ? undefined : className}
    >
      <defs>
        <linearGradient
          id={gradientId}
          gradientUnits="userSpaceOnUse"
          x1="6"
          y1="3"
          x2="42"
          y2="45"
        >
          <stop
            offset="0"
            stopColor="#22D3EE"
            style={{ stopColor: 'var(--accent)' }}
          />
          <stop
            offset="1"
            stopColor="#3B82F6"
            style={{ stopColor: 'var(--accent-2)' }}
          />
        </linearGradient>
      </defs>

      {/* Hexágono */}
      <path
        d="M24 3 L42.2 13.5 V34.5 L24 45 L5.8 34.5 V13.5 Z"
        fill={`url(#${gradientId})`}
        fillOpacity="0.08"
        stroke={`url(#${gradientId})`}
        strokeWidth="2"
        strokeLinejoin="round"
      />

      {/* Letra N */}
      <path
        d="M17 33 V15 L31 33 V15"
        stroke={`url(#${gradientId})`}
        strokeWidth="2.6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />

      {/* Nodos: dos rellenos y dos huecos */}
      <circle cx="17" cy="33" r="2.4" fill={`url(#${gradientId})`} />
      <circle cx="31" cy="15" r="2.4" fill={`url(#${gradientId})`} />
      <circle
        cx="17"
        cy="15"
        r="2.4"
        fill="#060B14"
        stroke={`url(#${gradientId})`}
        strokeWidth="1.6"
        style={{ fill: 'var(--bg-0)' }}
      />
      <circle
        cx="31"
        cy="33"
        r="2.4"
        fill="#060B14"
        stroke={`url(#${gradientId})`}
        strokeWidth="1.6"
        style={{ fill: 'var(--bg-0)' }}
      />
    </svg>
  )

  if (!showWordmark) {
    return mark
  }

  return (
    <span
      className={className}
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        gap: 'var(--space-3)',
      }}
    >
      {mark}
      <span
        style={{
          fontFamily: 'var(--font-display)',
          fontWeight: 'var(--weight-bold)',
          fontSize: `${Math.round(size * 0.5)}px`,
          letterSpacing: 'var(--tracking-wide)',
          lineHeight: 1,
          color: 'var(--text-1)',
        }}
      >
        NEXUM{' '}
        <span
          style={{ fontWeight: 'var(--weight-regular)', color: 'var(--accent)' }}
        >
          UNILAB
        </span>
      </span>
    </span>
  )
}