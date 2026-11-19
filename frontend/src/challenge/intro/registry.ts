import { lazy, type ComponentType, type LazyExoticComponent } from 'react'
import type { IntroConceptProps } from './types'
import { makeFamilyIntro } from './concepts/family/FamilyIntro'
import { FAMILIES } from './concepts/family/families'

/** Un composant de concept, éventuellement chargé à la demande (`lazy`). */
export type IntroConceptComponent =
  | ComponentType<IntroConceptProps>
  | LazyExoticComponent<ComponentType<IntroConceptProps>>

/**
 * Registre des cinématiques d'entrée « riches », indexées par le slug `introConcept` du scénario.
 *
 * Ajouter un concept = une seule entrée ici (SF-93c+), chargée en `lazy(() => import(...))`
 * pour que ses assets (photos, etc.) ne pèsent pas sur le bundle initial. Un slug absent ⇒
 * le shell joue l'intro générique.
 */
const CONCEPTS: Record<string, IntroConceptComponent> = {
  // Cinématique « riche » sur-mesure (photos étalonnées), réservée au nœud caching.
  'dossier-enquete': lazy(() => import('./concepts/dossier/DossierEnqueteIntro')),
  // Cinématiques « par famille » (SF-93c), rendu photographique : vraies photos Pexels
  // étalonnées, chargées en lazy pour ne pas peser sur le bundle initial.
  'fc-orchestration': lazy(() => import('./concepts/family/orchestration/OrchestrationIntro')),
  // Familles encore en rendu icônes (CSS/SVG), migrées vers la photo au fil de l'eau.
  ...Object.fromEntries(
    Object.keys(FAMILIES)
      .filter((slug) => slug !== 'fc-orchestration')
      .map((slug) => [slug, makeFamilyIntro(slug as keyof typeof FAMILIES)]),
  ),
}

/** Résout le composant de concept pour un slug, ou `null` si aucun (⇒ intro générique). */
export function resolveConcept(slug: string | null | undefined): IntroConceptComponent | null {
  if (!slug) return null
  return CONCEPTS[slug] ?? null
}
