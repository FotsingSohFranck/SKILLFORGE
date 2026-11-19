import type { GlyphName } from './glyphs'

/** Motif de fond propre à la famille (décline le halo/grille derrière la scène). */
export type FamilyMotif = 'orbit' | 'cloud' | 'flow' | 'shield' | 'code' | 'blueprint' | 'ai'

export interface FamilyConfig {
  /** Accent de la famille (couleur d'ancrage de la scène). */
  accent: string
  /** Mot-tampon révélé avec le titre (court, en capitales). */
  stamp: string
  /** Motif de fond. */
  motif: FamilyMotif
  /** 5 à 6 icônes thématiques assemblées autour du noyau (avec leur étiquette courte). */
  chips: Array<{ icon: GlyphName; label: string }>
}

/**
 * Catalogue des cinématiques d'entrée « par famille » (SF-93c).
 *
 * Une seule scène (moteur {@link FamilyIntro}) déclinée par ces configs : l'accent, le motif,
 * le tampon et le jeu d'icônes changent, la chorégraphie reste commune. Chaque parcours est
 * rattaché à une famille via le champ `introConcept` de ses scénarios (contenu), p. ex. :
 *
 * - `fc-orchestration` → kubernetes, kcna, cka, ckad, docker, dapr
 * - `fc-cloud`         → terraform, aws
 * - `fc-data`          → backend, backend-performance
 * - `fc-security`      → api-security
 * - `fc-code`          → rust, java-17-21
 * - `fc-architecture`  → software-design, software-architect
 * - `fc-ai`            → prompt-engineering
 */
export const FAMILIES = {
  'fc-orchestration': {
    accent: '#22b8cf',
    stamp: 'Orchestration',
    motif: 'orbit',
    chips: [
      { icon: 'pod', label: 'Pods' },
      { icon: 'cube', label: 'Conteneurs' },
      { icon: 'helm', label: 'Contrôle' },
      { icon: 'nodes', label: 'Nœuds' },
      { icon: 'gauge', label: 'Scaling' },
      { icon: 'server', label: 'Cluster' },
    ],
  },
  'fc-cloud': {
    accent: '#7c5cff',
    stamp: 'Infrastructure',
    motif: 'cloud',
    chips: [
      { icon: 'cloud', label: 'Cloud' },
      { icon: 'layers', label: 'Provisioning' },
      { icon: 'server', label: 'Ressources' },
      { icon: 'terminal', label: 'Plan' },
      { icon: 'database', label: 'État' },
    ],
  },
  'fc-data': {
    accent: '#3b82f6',
    stamp: 'Flux de données',
    motif: 'flow',
    chips: [
      { icon: 'database', label: 'Données' },
      { icon: 'flow', label: 'Pipeline' },
      { icon: 'bolt', label: 'Latence' },
      { icon: 'layers', label: 'Cache' },
      { icon: 'gauge', label: 'Débit' },
    ],
  },
  'fc-security': {
    accent: '#f5a623',
    stamp: 'Sécurité',
    motif: 'shield',
    chips: [
      { icon: 'shield', label: 'Défense' },
      { icon: 'lock', label: 'Chiffrement' },
      { icon: 'key', label: 'Accès' },
      { icon: 'scan', label: 'Audit' },
      { icon: 'bolt', label: 'Menace' },
    ],
  },
  'fc-code': {
    accent: '#a855f7',
    stamp: 'Compilation',
    motif: 'code',
    chips: [
      { icon: 'braces', label: 'Code' },
      { icon: 'cpu', label: 'Types' },
      { icon: 'branch', label: 'Flux' },
      { icon: 'package', label: 'Build' },
      { icon: 'terminal', label: 'Exécution' },
    ],
  },
  'fc-architecture': {
    accent: '#2d6cdf',
    stamp: 'Architecture',
    motif: 'blueprint',
    chips: [
      { icon: 'ruler', label: 'Plan' },
      { icon: 'graph', label: 'Composants' },
      { icon: 'layers', label: 'Couches' },
      { icon: 'nodes', label: 'Dépendances' },
      { icon: 'server', label: 'Déploiement' },
    ],
  },
  'fc-ai': {
    accent: '#8b5cf6',
    stamp: 'Inférence',
    motif: 'ai',
    chips: [
      { icon: 'spark', label: 'Modèle' },
      { icon: 'token', label: 'Tokens' },
      { icon: 'terminal', label: 'Prompt' },
      { icon: 'flow', label: 'Contexte' },
      { icon: 'gauge', label: 'Évaluation' },
    ],
  },
} satisfies Record<string, FamilyConfig>

export type FamilySlug = keyof typeof FAMILIES
