import type { CSSProperties } from 'react'
import type { IntroConceptProps } from '../../types'
import styles from './DossierEnqueteIntro.module.css'
import det1 from './assets/det1.jpg'
import srv2 from './assets/srv2.jpg'
import dc1 from './assets/dc1.jpg'
import city1 from './assets/city1.jpg'
import city2 from './assets/city2.jpg'

const MODE_LABEL: Record<IntroConceptProps['mode'], string> = {
  FORMATIF: 'Mode formatif',
  CERTIFICATIF: 'Mode certificatif',
}

/** Coordonnées des fils rouges : tous convergent vers le dossier central (500,300). */
const STRINGS: Array<[number, number, string]> = [
  [730, 120, '1.95s'],
  [150, 150, '2.04s'],
  [430, 80, '2.13s'],
  [830, 450, '2.22s'],
  [170, 460, '2.31s'],
  [470, 480, '2.40s'],
  [730, 500, '2.49s'],
]

/**
 * Concept d'entrée « Dossier d'enquête » (SF-93b). Rendu film : tableau d'enquête (vraies photos
 * étalonnées, fiches data, fils rouges) qui s'assemble, puis révélation du dossier. Le zoom de
 * sortie vers l'épreuve est porté par le shell {@link ChallengeIntro}.
 */
export default function DossierEnqueteIntro({ title, mode, playing }: IntroConceptProps) {
  return (
    <div className={[styles.scene, playing ? styles.playing : ''].filter(Boolean).join(' ')}>
      <div className={styles.ambient} style={{ backgroundImage: `url(${city2})` }} aria-hidden="true" />
      <div className={styles.grain} aria-hidden="true" />
      <div className={styles.vignette} aria-hidden="true" />

      <div className={styles.board}>
        <div className={styles.spotlight} aria-hidden="true" />

        <svg className={styles.strings} viewBox="0 0 1000 600" preserveAspectRatio="none" aria-hidden="true">
          {STRINGS.map(([x, y, sd]) => (
            <line
              key={`${x}-${y}`}
              x1="500"
              y1="300"
              x2={x}
              y2={y}
              pathLength={1}
              style={{ '--sd': sd } as CSSProperties}
            />
          ))}
        </svg>

        {/* Photo : scène de crime (pièce maîtresse) */}
        <figure className={[styles.piece, styles.polaroid, styles.pDet1].join(' ')}>
          <span className={styles.pin} />
          <div className={styles.shot}>
            <i style={{ backgroundImage: `url(${det1})` }} />
          </div>
          <figcaption className={styles.caption}>Relevé · 18:04</figcaption>
        </figure>

        {/* Photo : baie serveur */}
        <figure className={[styles.piece, styles.polaroid, styles.pSrv2].join(' ')}>
          <span className={styles.pin} />
          <div className={styles.shot}>
            <i style={{ backgroundImage: `url(${srv2})` }} />
          </div>
          <figcaption className={styles.caption}>Scène : le cache</figcaption>
        </figure>

        {/* Fiche : monitoring */}
        <figure className={[styles.piece, styles.pMetric, styles.card].join(' ')}>
          <span className={styles.pin} />
          <p className={styles.tag}>Monitoring · 18:00</p>
          <div className={styles.big}>p95 1.8s</div>
          <div className={styles.meter}>
            <i />
          </div>
          <p className={styles.tag} style={{ margin: '1cqmin 0 0' }}>
            CPU base · 90 %
          </p>
        </figure>

        {/* Photo : stockage */}
        <figure className={[styles.piece, styles.polaroid, styles.pDc1].join(' ')}>
          <span className={styles.pin} />
          <div className={styles.shot}>
            <i style={{ backgroundImage: `url(${dc1})` }} />
          </div>
          <figcaption className={styles.caption}>Stockage · 1.2 TB</figcaption>
        </figure>

        {/* Photo : dernière sortie */}
        <figure className={[styles.piece, styles.polaroid, styles.pCity1].join(' ')}>
          <span className={styles.pin} />
          <div className={styles.shot}>
            <i style={{ backgroundImage: `url(${city1})` }} />
          </div>
          <figcaption className={styles.caption}>Dernière sortie</figcaption>
        </figure>

        {/* Fiche : log */}
        <figure className={[styles.piece, styles.pLog, styles.card].join(' ')}>
          <span className={styles.pin} />
          <p className={styles.tag}>catalogue.log</p>
          <code>GET /catalogue 200 1842ms</code>
          <code className={styles.err}>WARN cache miss ratio 0.98</code>
          <code className={styles.err}>ERR stale value served</code>
        </figure>

        {/* Post-it */}
        <figure className={[styles.piece, styles.pPostit, styles.card].join(' ')}>
          <span className={styles.pin} />
          <p className={styles.scrawl}>
            données
            <br />
            périmées&nbsp;?!
          </p>
        </figure>

        <div className={styles.flash} aria-hidden="true" />
        <div className={styles.reveal}>
          <span className={styles.folder} aria-hidden="true" />
          <p className={styles.revealKicker}>Final Challenge</p>
          <h1 className={styles.revealTitle}>{title}</h1>
          <span className={styles.mode}>{MODE_LABEL[mode]}</span>
          <span className={styles.stamp}>DOSSIER OUVERT</span>
        </div>
      </div>
    </div>
  )
}
