import type { ComponentType, LazyExoticComponent } from 'react'
import type { IntroConceptProps } from './types'

/** Un composant de concept, éventuellement chargé à la demande (`lazy`). */
export type IntroConceptComponent =
  | ComponentType<IntroConceptProps>
  | LazyExoticComponent<ComponentType<IntroConceptProps>>

/**
 * Registre des cinématiques d'entrée « riches », indexées par le slug `introConcept` du scénario.
 *
 * Ajouter un concept = une seule entrée ici (SF-93c+), idéalement en `lazy(() => import(...))`
 * pour ne pas alourdir le bundle initial. Un slug absent ⇒ le shell joue l'intro générique.
 *
 * SF-93b ajoutera :
 *   'dossier-enquete': lazy(() => import('./concepts/DossierEnqueteIntro')),
 */
const CONCEPTS: Record<string, IntroConceptComponent> = {}

/** Résout le composant de concept pour un slug, ou `null` si aucun (⇒ intro générique). */
export function resolveConcept(slug: string | null | undefined): IntroConceptComponent | null {
  if (!slug) return null
  return CONCEPTS[slug] ?? null
}
