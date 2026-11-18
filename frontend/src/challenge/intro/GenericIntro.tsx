import type { IntroConceptProps } from './types'
import styles from './GenericIntro.module.css'

const MODE_LABEL: Record<IntroConceptProps['mode'], string> = {
  FORMATIF: 'Mode formatif',
  CERTIFICATIF: 'Mode certificatif',
}

/**
 * Cinématique d'entrée générique (repli SF-93a) : emblème animé + titre de la mission.
 * Sobre et aux couleurs de la marque — les concepts thématiques riches viennent en SF-93b+.
 */
export default function GenericIntro({ title, mode, playing }: IntroConceptProps) {
  return (
    <div className={[styles.scene, playing ? styles.playing : ''].filter(Boolean).join(' ')}>
      <div className={styles.emblem} aria-hidden="true" />
      <div className={styles.content}>
        <p className={styles.kicker}>Final Challenge</p>
        <h1 className={styles.title}>{title}</h1>
        <span className={styles.badge}>{MODE_LABEL[mode]}</span>
      </div>
    </div>
  )
}
