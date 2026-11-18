import type { ChallengeMode } from '../../api/challenge'

/**
 * Contrat d'un composant « concept » de cinématique d'entrée (SF-93).
 *
 * Un concept est purement décoratif : il compose sa scène et ne pilote ni le zoom, ni le bouton
 * d'entrée, ni l'accessibilité — tout cela est porté par le shell {@link ChallengeIntro}. Il reçoit
 * seulement de quoi afficher sa scène et l'indicateur `playing` pour déclencher son animation
 * d'assemblage (l'état au repos = scène composée).
 */
export interface IntroConceptProps {
  /** Titre de la mission (objectif du scénario). */
  title: string
  /** Mode d'évaluation, pour un éventuel badge. */
  mode: ChallengeMode
  /** true pendant que l'assemblage se joue ; false ⇒ scène composée (repos / reduced-motion). */
  playing: boolean
}
