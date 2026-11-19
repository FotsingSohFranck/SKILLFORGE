import type { CSSProperties } from 'react'
import type { IntroConceptProps } from '../../types'
import { FAMILIES, type FamilySlug } from './families'
import { Glyph } from './glyphs'
import styles from './FamilyIntro.module.css'

const MODE_LABEL: Record<IntroConceptProps['mode'], string> = {
  FORMATIF: 'Mode formatif',
  CERTIFICATIF: 'Mode certificatif',
}

/** Rayon de l'anneau (en unités de conteneur) où se posent les icônes. */
const RADIUS = 33

/** Position polaire d'une puce i parmi n, départ en haut, sens horaire. */
function polar(i: number, n: number) {
  const a = (-90 + (360 / n) * i) * (Math.PI / 180)
  return { x: Math.cos(a) * RADIUS, y: Math.sin(a) * RADIUS }
}

/**
 * Moteur de cinématique d'entrée « par famille » (SF-93c). Une scène unique — noyau central,
 * icônes thématiques qui s'assemblent en anneau, connecteurs qui se tracent, puis révélation du
 * titre — déclinée par la {@link FAMILIES config de famille} (accent, motif, tampon, icônes).
 *
 * Purement décoratif et 100 % CSS/SVG (aucun asset). L'état au repos (`playing=false` ou
 * `prefers-reduced-motion`) est la scène déjà composée : pas de « saut » à l'arrivée.
 */
function FamilyIntro({ slug, title, mode, playing }: IntroConceptProps & { slug: FamilySlug }) {
  const fam = FAMILIES[slug]
  const n = fam.chips.length
  const sceneStyle = { '--accent': fam.accent } as CSSProperties

  return (
    <div
      className={[styles.scene, playing ? styles.playing : ''].filter(Boolean).join(' ')}
      data-motif={fam.motif}
      style={sceneStyle}
    >
      <div className={styles.field} aria-hidden="true" />
      <div className={styles.halo} aria-hidden="true" />

      <div className={styles.rig}>
        {/* Connecteurs noyau → icônes */}
        <svg className={styles.links} viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
          {fam.chips.map((c, i) => {
            const { x, y } = polar(i, n)
            return (
              <line
                key={c.label}
                x1="50"
                y1="50"
                x2={50 + x}
                y2={50 + y}
                pathLength={1}
                style={{ '--sd': `${0.9 + i * 0.09}s` } as CSSProperties}
              />
            )
          })}
        </svg>

        {/* Icônes thématiques assemblées en anneau */}
        {fam.chips.map((c, i) => {
          const { x, y } = polar(i, n)
          const style = {
            '--tx': `${x}cqmin`,
            '--ty': `${y}cqmin`,
            '--d': `${0.5 + i * 0.1}s`,
          } as CSSProperties
          return (
            <div key={c.label} className={styles.chip} style={style}>
              <span className={styles.icon}>
                <Glyph name={c.icon} />
              </span>
              <span className={styles.label}>{c.label}</span>
            </div>
          )
        })}

        {/* Noyau central */}
        <div className={styles.core} aria-hidden="true">
          <span className={styles.coreRing} />
          <span className={styles.coreDot} />
        </div>
      </div>

      <div className={styles.flash} aria-hidden="true" />
      <div className={styles.reveal}>
        <p className={styles.kicker}>Final Challenge</p>
        <h1 className={styles.title}>{title}</h1>
        <span className={styles.badge}>{MODE_LABEL[mode]}</span>
        <span className={styles.stamp}>{fam.stamp}</span>
      </div>
    </div>
  )
}

/** Fabrique un composant de concept lié à une famille, pour l'inscrire au registre. */
export function makeFamilyIntro(slug: FamilySlug) {
  const Bound = (props: IntroConceptProps) => <FamilyIntro {...props} slug={slug} />
  Bound.displayName = `FamilyIntro(${slug})`
  return Bound
}
