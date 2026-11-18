import { Suspense, useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import type { ChallengeMode } from '../../api/challenge'
import GenericIntro from './GenericIntro'
import { resolveConcept } from './registry'
import styles from './ChallengeIntro.module.css'

const DIVE_MS = 760

interface ChallengeIntroProps {
  /** Slug du concept (SF-93) ; null/inconnu ⇒ intro générique. */
  concept: string | null
  /** Titre de la mission affiché par le concept. */
  title: string
  mode: ChallengeMode
  /** Appelé une fois la plongée terminée (ou immédiatement si Passer/Échap). */
  onEnter: () => void
}

function usePrefersReducedMotion(): boolean {
  const [reduce, setReduce] = useState(
    () => typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches,
  )
  useEffect(() => {
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)')
    const onChange = () => setReduce(mq.matches)
    mq.addEventListener('change', onChange)
    return () => mq.removeEventListener('change', onChange)
  }, [])
  return reduce
}

/**
 * Cinématique d'entrée du Final Challenge (SF-93a). Compose la scène du concept, puis l'apprenant
 * clique pour « plonger » (zoom) dans l'épreuve. Porte toute la plomberie : Passer, Échap,
 * `prefers-reduced-motion` (pas de zoom, entrée directe), révélation des contrôles, bascule.
 */
export function ChallengeIntro({ concept, title, mode, onEnter }: ChallengeIntroProps) {
  const reduce = usePrefersReducedMotion()
  const Concept = resolveConcept(concept) ?? GenericIntro
  const [playing, setPlaying] = useState(false)
  const [ready, setReady] = useState(false)
  const [diving, setDiving] = useState(false)

  // onEnter via ref : évite les closures périmées et de re-câbler les effets à chaque rendu.
  const onEnterRef = useRef(onEnter)
  onEnterRef.current = onEnter

  // Déclenche l'assemblage et révèle le bouton d'entrée une fois la scène posée.
  useEffect(() => {
    if (reduce) {
      setReady(true)
      return
    }
    const raf = requestAnimationFrame(() => setPlaying(true))
    const t = window.setTimeout(() => setReady(true), 1500)
    return () => {
      cancelAnimationFrame(raf)
      window.clearTimeout(t)
    }
  }, [reduce])

  // Échap = entrer directement, sans la plongée.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onEnterRef.current()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [])

  function dive() {
    if (diving) return
    if (reduce) {
      onEnterRef.current()
      return
    }
    setDiving(true)
    window.setTimeout(() => onEnterRef.current(), DIVE_MS)
  }

  // Rendu via portail sur <body> : la cinématique doit recouvrir tout l'écran, or la zone de
  // contenu de l'app (`view-transition-name: page`) crée un contexte d'empilement qui piégerait
  // l'overlay sous le header. Le portail l'en fait sortir.
  return createPortal(
    <div className={styles.stage} data-diving={diving}>
      <div className={styles.scaler}>
        <Suspense fallback={null}>
          <Concept title={title} mode={mode} playing={playing} />
        </Suspense>
      </div>
      <div className={styles.flash} aria-hidden="true" />

      <button
        type="button"
        className={styles.skip}
        onClick={() => onEnterRef.current()}
        aria-label="Passer l'introduction"
      >
        Passer ›
      </button>
      <div className={styles.controls} data-ready={ready}>
        <button type="button" className={styles.enter} onClick={dive}>
          Entrer dans l'épreuve ›
        </button>
      </div>
    </div>,
    document.body,
  )
}
