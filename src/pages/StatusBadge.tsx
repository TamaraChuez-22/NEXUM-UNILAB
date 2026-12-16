import type { ReactNode } from 'react';
import type { Tone } from './labels';
import styles from './shared.module.css';

const TONE_CLASS: Record<Tone, string> = {
  ok: styles.badgeOk,
  warn: styles.badgeWarn,
  danger: styles.badgeDanger,
  info: styles.badgeInfo,
  muted: styles.badgeMuted,
};

/** Insignia de estado: el texto lleva el significado; el color solo lo refuerza. */
export function StatusBadge({
  tone,
  children,
}: {
  tone: Tone;
  children: ReactNode;
}) {
  return (
    <span className={`${styles.badge} ${TONE_CLASS[tone]}`}>{children}</span>
  );
}