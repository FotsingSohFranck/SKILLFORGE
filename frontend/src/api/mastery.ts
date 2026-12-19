import { apiFetch } from './client'

/** Épreuve de maîtrise adaptative (SF-95) — client HTTP typé. Aucune correction n'est exposée. */

export type MasteryStatus = 'IN_PROGRESS' | 'PASSED' | 'FAILED'

export interface MasteryQuestion {
  index: number
  competency: string
  difficulty: number
  /** Vrai si la question est du renfort (remédiation après une erreur), non notée pour la maîtrise. */
  remediation: boolean
  type: string
  prompt: string
  code: string | null
  options: string[]
}

export interface MasteryCompetencyProgress {
  competency: string
  masteredTiers: number
  totalTiers: number
}

export interface MasteryStep {
  status: MasteryStatus
  served: number
  correctTotal: number
  wrongTotal: number
  /** Progression de maîtrise sur [0,1] (paliers maîtrisés / paliers totaux). */
  masteryProgress: number
  /** Détail par compétence (paliers maîtrisés / total) pour l'écran de résultat. */
  competencyProgress: MasteryCompetencyProgress[]
  /** Prochaine question à répondre, ou null si l'épreuve est terminée. */
  question: MasteryQuestion | null
}

export interface MasteryCompetency {
  key: string
  label: string
  weight: number
}

export interface MasterySession {
  attemptId: string
  title: string
  objective: string | null
  /** Slug de la cinématique d'intro (SF-93), repris du Final Challenge ; null ⇒ intro générique. */
  introConcept: string | null
  passTarget: number
  competencies: MasteryCompetency[]
  step: MasteryStep
}

export interface MasteryAnswer {
  correct: boolean
  /** Vrai si la réponse comptait pour la maîtrise (false pour une question de renfort). */
  graded: boolean
  justification: string | null
  remediation: string | null
  next: MasteryStep
}

/** Indique si le nœud dispose d'une banque de maîtrise (SF-95e : masquer le bouton sinon). */
export function getMasteryAvailability(nodeId: string): Promise<boolean> {
  return apiFetch<{ available: boolean }>('GET', `/mastery/nodes/${nodeId}/availability`).then(
    (r) => r.available,
  )
}

/** Démarre une tentative d'épreuve de maîtrise sur le nœud. */
export function startMastery(nodeId: string): Promise<MasterySession> {
  return apiFetch<MasterySession>('POST', `/mastery/nodes/${nodeId}/attempts`)
}

/** Reprend une tentative (rejoue le journal côté serveur). */
export function getMasteryState(attemptId: string): Promise<MasterySession> {
  return apiFetch<MasterySession>('GET', `/mastery/attempts/${attemptId}`)
}

/** Répond à la question courante ; `chosen` = indices des options sélectionnées. */
export function answerMastery(attemptId: string, chosen: number[]): Promise<MasteryAnswer> {
  return apiFetch<MasteryAnswer>('POST', `/mastery/attempts/${attemptId}/answer`, { chosen })
}
