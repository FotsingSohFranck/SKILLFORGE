import type { CSSProperties } from 'react'
import type { IntroConceptProps } from '../../types'
import styles from './PhotoScene.module.css'

const MODE_LABEL: Record<IntroConceptProps['mode'], string> = {
  FORMATIF: 'Mode formatif',
  CERTIFICATIF: 'Mode certificatif',
}

/** Une carte photo du tableau (vraie image + légende courte). */
export interface PhotoCard {
  /** URL de l'image importée (Vite) — photo Pexels recadrée/étalonnée. */
  src: string
  /** Légende courte affichée sous la photo. */
  label: string
}

export interface PhotoSceneConfig {
  /** Accent de la famille (teinte d'étalonnage + typographie). */
  accent: string
  /** Mot-tampon révélé avec le titre. */
  stamp: string
  /** Photo d'ambiance (fond plein cadre, assombri). */
  ambient: string
  /** 4 à 5 cartes photo assemblées autour de la révélation. */
  cards: PhotoCard[]
}

/** Emplacements fixes (x %, y %, rotation) : les cartes s'y posent dans l'ordre. */
const SLOTS: Array<{ x: number; y: number; rot: number }> = [
  { x: 15, y: 20, rot: -5 },
  { x: 71, y: 15, rot: 4 },
  { x: 9, y: 58, rot: 3 },
  { x: 67, y: 60, rot: -4 },
  { x: 41, y: 77, rot: 2 },
]

/**
 * Scène d'entrée « photographique » (SF-93c). Rendu film : une photo d'ambiance étalonnée à
 * l'accent, un tableau de **vraies photos** (cartes polaroid) qui s'assemble, puis la révélation
 * du titre. Déclinée par famille via {@link PhotoSceneConfig}. Le zoom de sortie est porté par le
 * shell {@link ChallengeIntro}. Scène cinéma : fond sombre et texte clair dans les deux thèmes.
 */
export function PhotoScene({
  config,
  title,
  mode,
  playing,
}: IntroConceptProps & { config: PhotoSceneConfig }) {
  const sceneStyle = { '--accent': config.accent } as CSSProperties
  return (
    <div
      className={[styles.scene, playing ? styles.playing : ''].filter(Boolean).join(' ')}
      style={sceneStyle}
    >
      <div className={styles.ambient} style={{ backgroundImage: `url(${config.ambient})` }} aria-hidden="true" />
      <div className={styles.tint} aria-hidden="true" />
      <div className={styles.grain} aria-hidden="true" />
      <div className={styles.vignette} aria-hidden="true" />

      <div className={styles.board}>
        {config.cards.slice(0, SLOTS.length).map((card, i) => {
          const slot = SLOTS[i]
          const style = {
            '--cx': `${slot.x}cqw`,
            '--cy': `${slot.y}cqh`,
            '--rot': `${slot.rot}deg`,
            '--d': `${0.45 + i * 0.12}s`,
          } as CSSProperties
          return (
            <figure key={card.label} className={styles.card} style={style}>
              <span className={styles.pin} aria-hidden="true" />
              <div className={styles.shot}>
                <i style={{ backgroundImage: `url(${card.src})` }} />
              </div>
              <figcaption className={styles.caption}>{card.label}</figcaption>
            </figure>
          )
        })}

        <div className={styles.flash} aria-hidden="true" />
        <div className={styles.reveal}>
          <p className={styles.kicker}>Final Challenge</p>
          <h1 className={styles.title}>{title}</h1>
          <span className={styles.badge}>{MODE_LABEL[mode]}</span>
          <span className={styles.stamp}>{config.stamp}</span>
        </div>
      </div>
    </div>
  )
}

/** Fabrique un composant de concept lié à une config photo, pour le registre (chargé en lazy). */
export function makePhotoScene(config: PhotoSceneConfig) {
  const Bound = (props: IntroConceptProps) => <PhotoScene {...props} config={config} />
  Bound.displayName = `PhotoScene(${config.stamp})`
  return Bound
}
