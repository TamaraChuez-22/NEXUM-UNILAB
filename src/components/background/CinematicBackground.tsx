import { useCallback, useState, useSyncExternalStore } from 'react'
import styles from './CinematicBackground.module.css'

interface CinematicBackgroundProps {
  /**
   * Ruta de un video de fondo, por ejemplo '/assets/video/laboratorio.mp4'.
   * Si se omite, NO se crea ningún <video> ni se pide ningún recurso: solo
   * se ve el fondo CSS.
   */
  videoSrc?: string
  /**
   * Imagen fija del mismo video, por ejemplo '/assets/img/laboratorio.jpg'.
   * Solo se usa junto con `videoSrc`. Se muestra desde el primer momento, para
   * que no haya un salto visual mientras el video carga o si el navegador
   * bloquea la reproducción automática.
   */
  poster?: string
}

const REDUCED_MOTION = '(prefers-reduced-motion: reduce)'
const SMALL_SCREEN = '(max-width: 639px)'

/** Suscribe un componente a un media query y se actualiza si cambia. */
function useMediaQuery(query: string): boolean {
  const subscribe = useCallback(
    (onChange: () => void) => {
      const list = window.matchMedia(query)
      list.addEventListener('change', onChange)
      return () => list.removeEventListener('change', onChange)
    },
    [query],
  )

  return useSyncExternalStore(
    subscribe,
    () => window.matchMedia(query).matches,
    () => false,
  )
}

interface NetworkInformationLike {
  saveData?: boolean
  effectiveType?: string
}

/**
 * Conexión lenta o ahorro de datos activado. `navigator.connection` no está
 * disponible en todos los navegadores: si no existe, no se asume nada.
 */
function hasConstrainedNetwork(): boolean {
  const connection = (
    navigator as Navigator & { connection?: NetworkInformationLike }
  ).connection
  return (
    connection?.saveData === true ||
    connection?.effectiveType === 'slow-2g' ||
    connection?.effectiveType === '2g'
  )
}

/**
 * Fondo cinematográfico decorativo para la bienvenida y el login.
 *
 * Por defecto es solo CSS. El video es opcional y solo se carga cuando se
 * cumplen TODAS estas condiciones: hay `videoSrc`, el usuario no pidió reducir
 * el movimiento, la pantalla no es pequeña y la conexión no es lenta ni de
 * ahorro de datos. En cualquier otro caso se ve el fondo CSS.
 */
export function CinematicBackground({
  videoSrc,
  poster,
}: CinematicBackgroundProps) {
  const prefersReducedMotion = useMediaQuery(REDUCED_MOTION)
  const isSmallScreen = useMediaQuery(SMALL_SCREEN)
  const [isPlaying, setIsPlaying] = useState(false)

  const allowVideo =
    Boolean(videoSrc) &&
    !prefersReducedMotion &&
    !isSmallScreen &&
    !hasConstrainedNetwork()

  // Con poster, el video se muestra desde el inicio (verá la imagen fija).
  // Sin poster, aparece con un fundido cuando empieza a reproducirse.
  const videoVisible = isPlaying || Boolean(poster)

  return (
    <div className={styles.root} aria-hidden="true">
      <div className={styles.base} />
      <div className={styles.glow} />

      <div className={styles.floor}>
        <div className={styles.plane}>
          <div className={styles.grid} />
        </div>
      </div>

      <div className={styles.beams}>
        <span className={styles.beam} />
        <span className={styles.beam} />
        <span className={styles.beam} />
        <span className={styles.beam} />
        <span className={styles.beam} />
      </div>

      {allowVideo ? (
        <video
          className={
            videoVisible ? `${styles.video} ${styles.videoReady}` : styles.video
          }
          src={videoSrc}
          poster={poster}
          autoPlay
          muted
          loop
          playsInline
          preload="metadata"
          tabIndex={-1}
          disablePictureInPicture
          onPlaying={() => setIsPlaying(true)}
        />
      ) : null}

      <div className={styles.scrim} />
    </div>
  )
}