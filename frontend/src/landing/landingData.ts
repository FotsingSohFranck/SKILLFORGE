/**
 * Données statiques de la landing page publique — calquées STRICTEMENT sur la maquette
 * (maquette/landing-page/Main.dc.html). Images = photos dédiées à la landing
 * (public/images/landing), distinctes des images de parcours. Couleurs = palette réelle.
 */

export type PathCategory = 'Parcours' | 'Certification'

/** Image dédiée à la landing (public/images/landing/<name>.jpg). */
export function landingImg(name: string): string {
  return `/images/landing/${name}.jpg`
}

export interface LandingPath {
  slug: string
  name: string
  nodes: number
  category: PathCategory
  outcome: string
  blurb: string
  /** Visuel de couverture (photo dédiée landing, pas l'image du parcours). */
  cover: string
}

export const LANDING_PATHS: LandingPath[] = [
  { slug: 'backend', name: 'Développeur Backend', nodes: 26, category: 'Parcours', outcome: 'Déploie une API robuste en production', blurb: 'Conception, données et performance, de bout en bout.', cover: 'code' },
  { slug: 'java-17-21', name: 'Java 17 → 21', nodes: 26, category: 'Parcours', outcome: 'Maîtrise le Java moderne', blurb: 'Records, sealed, pattern matching et virtual threads.', cover: 'laptop' },
  { slug: 'backend-performance', name: 'Backend Performance', nodes: 18, category: 'Parcours', outcome: 'Optimise la perf de ton backend', blurb: 'Profilage, caches, requêtes et latence maîtrisée.', cover: 'data' },
  { slug: 'api-security', name: 'API Security', nodes: 18, category: 'Parcours', outcome: 'Sécurise une API de bout en bout', blurb: 'AuthN/Z, OWASP, durcissement et bonnes pratiques.', cover: 'security' },
  { slug: 'software-design', name: 'Software Design', nodes: 22, category: 'Parcours', outcome: 'Conçois un code maintenable', blurb: 'Principes, patterns et qualité logicielle.', cover: 'architecture' },
  { slug: 'software-architect', name: 'Software Architect', nodes: 23, category: 'Parcours', outcome: "Décide d'une architecture à l'échelle", blurb: 'Styles, compromis et décisions documentées.', cover: 'network' },
  { slug: 'kubernetes', name: 'Kubernetes', nodes: 20, category: 'Parcours', outcome: 'Opère un cluster en production', blurb: 'Déploiement, réseau, stockage et dépannage.', cover: 'kubernetes' },
  { slug: 'docker', name: 'Docker', nodes: 16, category: 'Parcours', outcome: "Conteneurise n'importe quelle app", blurb: 'Images, volumes, réseaux et Compose.', cover: 'containers' },
  { slug: 'dapr', name: 'Dapr', nodes: 20, category: 'Parcours', outcome: 'Bâtis des microservices portables', blurb: 'Building blocks, pub/sub, state et invocation.', cover: 'teamwork' },
  { slug: 'terraform', name: 'Terraform', nodes: 19, category: 'Parcours', outcome: 'Provisionne ton infra en IaC', blurb: 'Modules, state et environnements reproductibles.', cover: 'cloud' },
  { slug: 'aws', name: 'AWS', nodes: 18, category: 'Parcours', outcome: 'Déploie sur AWS proprement', blurb: 'Services clés et bonnes pratiques cloud.', cover: 'servers' },
  { slug: 'rust', name: 'Rust', nodes: 20, category: 'Parcours', outcome: 'Écris du Rust sûr et concurrent', blurb: 'Ownership, borrow checker et concurrence.', cover: 'circuit' },
  { slug: 'prompt-engineering', name: 'Prompt Engineering', nodes: 18, category: 'Parcours', outcome: 'Conçois des prompts LLM fiables', blurb: 'Techniques, évaluation et garde-fous.', cover: 'study' },
  { slug: 'kcna', name: 'KCNA', nodes: 15, category: 'Certification', outcome: 'Prépare-toi à la KCNA', blurb: 'Fondamentaux Kubernetes et cloud native.', cover: 'kubernetes' },
  { slug: 'cka', name: 'CKA', nodes: 15, category: 'Certification', outcome: 'Prépare-toi à la CKA', blurb: 'Administration Kubernetes, examen blanc.', cover: 'containers' },
  { slug: 'ckad', name: 'CKAD', nodes: 15, category: 'Certification', outcome: 'Prépare-toi à la CKAD', blurb: "Développement d'applications K8s, examen blanc.", cover: 'certification' },
]

/* --- Méga-menus (pleine largeur, colonnes + carte à la une) --- */
export interface MegaLink { title: string; sub: string; href: string; to?: string }
export interface MegaFeature { eyebrow: string; title: string; cta: string; img: string; href: string; to?: string }
export interface MegaMenu { label: string; cols: MegaLink[]; colsTemplate?: string; feature?: MegaFeature }

export const MEGA_MENUS: MegaMenu[] = [
  {
    label: 'Parcours',
    cols: [
      { title: 'Backend', sub: 'API, données, performance', href: '#parcours', to: '/parcours/backend' },
      { title: 'Kubernetes', sub: 'Orchestration cloud native', href: '#parcours', to: '/parcours/kubernetes' },
      { title: 'Rust', sub: 'Systèmes, sûreté mémoire', href: '#parcours', to: '/parcours/rust' },
      { title: 'API Security', sub: 'AuthN/Z, OWASP', href: '#parcours', to: '/parcours/api-security' },
      { title: 'Terraform', sub: 'Infrastructure as code', href: '#parcours', to: '/parcours/terraform' },
      { title: 'Prompt Engineering', sub: 'IA appliquée', href: '#parcours', to: '/parcours/prompt-engineering' },
    ],
    feature: { eyebrow: 'À LA UNE', title: 'Les 19 parcours, du socle au pro', cta: 'Explorer →', img: landingImg('containers'), href: '#parcours', to: '/parcours' },
  },
  {
    label: 'Fonctionnalités',
    cols: [
      { title: 'Maîtrise adaptative', sub: 'Remédiation par compétence', href: '#ecosysteme' },
      { title: 'Labs exécutables', sub: 'Vrai terminal en conteneur', href: '#ecosysteme' },
      { title: 'Final Challenge', sub: 'Mission immersive', href: '#ecosysteme' },
      { title: 'Parcours en graphe', sub: 'Reprise exacte', href: '#ecosysteme' },
      { title: 'XP, niveaux, badges', sub: 'Gamification intégrée', href: '#ecosysteme' },
      { title: 'Examens blancs', sub: 'Chronométrés, par domaine', href: '#certifs' },
    ],
    feature: { eyebrow: 'GUIDE', title: 'Comment marche la maîtrise adaptative', cta: 'Lire →', img: landingImg('laptop'), href: '#ecosysteme' },
  },
  {
    label: 'Pour qui',
    colsTemplate: '1fr 1fr 1fr',
    cols: [
      { title: 'Monter en compétence', sub: 'Du débutant au niveau pro', href: '#objectifs' },
      { title: 'Se certifier', sub: 'KCNA, CKA, CKAD', href: '#objectifs' },
      { title: 'Pratiquer', sub: 'Labs et défis de code', href: '#objectifs' },
    ],
  },
  {
    label: 'Certifications',
    cols: [
      { title: 'KCNA', sub: 'Kubernetes & Cloud Native Associate', href: '#certifs', to: '/parcours/kcna' },
      { title: 'CKA', sub: 'Certified Kubernetes Administrator', href: '#certifs', to: '/parcours/cka' },
      { title: 'CKAD', sub: 'Certified Kubernetes App Developer', href: '#certifs', to: '/parcours/ckad' },
      { title: 'Examens blancs', sub: 'MCQ + tâches hands-on', href: '#certifs', to: '/parcours' },
    ],
    feature: { eyebrow: 'PRÉPA', title: "Réussir l'examen blanc CKAD", cta: 'Se préparer →', img: landingImg('certification'), href: '#certifs', to: '/parcours/ckad' },
  },
]

/* --- Contenus à la une (4 cartes image, sans titre de section) --- */
export interface Featured { badge: string; title: string; img: string }

export const FEATURED: Featured[] = [
  { badge: 'NOUVEAU PARCOURS', title: 'Kubernetes, du cluster au CKA', img: landingImg('kubernetes') },
  { badge: 'GUIDE', title: 'Comment marche la maîtrise adaptative', img: landingImg('study') },
  { badge: 'LAB', title: 'Valider un nœud dans un vrai terminal', img: landingImg('terminal') },
  { badge: 'CERTIFICATION', title: "Réussir l'examen blanc CKAD", img: landingImg('certification') },
]

/* --- Objectifs (3 cartes image) --- */
export interface ObjectiveCard { title: string; text: string; img: string; href: string }

export const OBJECTIVE_CARDS: ObjectiveCard[] = [
  { title: 'Monter en compétence', text: "Des fondamentaux solides jusqu'au niveau pro, en pratiquant à chaque étape.", img: landingImg('study'), href: '#parcours' },
  { title: 'Se certifier', text: 'Parcours KCNA, CKA, CKAD avec examens blancs chronométrés et items hands-on.', img: landingImg('certification'), href: '#certifs' },
  { title: 'Pratiquer sur du concret', text: 'Labs exécutables en conteneur et défis de code : tu valides en faisant.', img: landingImg('code'), href: '#ecosysteme' },
]

/* --- Piliers « Notre écosystème » (arcs couleurs familles) --- */
export interface Pillar { name: string; line1: string; line2: string; from: string; to: string }

export const ECOSYSTEM_PILLARS: Pillar[] = [
  { name: 'Parcours', line1: '16 parcours', line2: 'du débutant au pro', from: '#a855f7', to: '#7c5cff' },
  { name: 'Nœuds', line1: '~315 nœuds', line2: 'de contenu & de pratique', from: '#2d6cdf', to: '#3b82f6' },
  { name: 'Évaluations', line1: 'Quiz, examens blancs', line2: '& épreuve de maîtrise', from: '#22b8cf', to: '#2d6cdf' },
  { name: 'Défis', line1: 'Un défi immersif', line2: 'à la fin de chaque nœud', from: '#f5a623', to: '#a855f7' },
]

/* --- Technologies (logo devicon, ou icône inline : lock / sparkle) --- */
export interface Tech { label: string; icon: string | null; svg?: 'lock' | 'sparkle' }

export const LANDING_TECH: Tech[] = [
  { label: 'Java', icon: 'java/java-original.svg' },
  { label: 'Spring', icon: 'spring/spring-original.svg' },
  { label: 'Kubernetes', icon: 'kubernetes/kubernetes-plain.svg' },
  { label: 'Docker', icon: 'docker/docker-original.svg' },
  { label: 'Terraform', icon: 'terraform/terraform-original.svg' },
  { label: 'AWS', icon: 'amazonwebservices/amazonwebservices-original-wordmark.svg' },
  { label: 'Rust', icon: 'rust/rust-original.svg' },
  { label: 'API Security', icon: null, svg: 'lock' },
  { label: 'Dapr', icon: null },
  { label: 'Prompt Engineering', icon: null, svg: 'sparkle' },
]

export const DEVICON_BASE = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons'

/* --- Chiffres (bande sombre) --- */
export interface StatItem { value: string; label: string }

export const STATS: StatItem[] = [
  { value: '19', label: 'parcours, du socle au pointu' },
  { value: '315', label: "nœuds d'apprentissage" },
  { value: '3 100+', label: 'questions de quiz' },
  { value: '3', label: 'certifs préparées (KCNA/CKA/CKAD)' },
]
