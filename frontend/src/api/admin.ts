import { apiFetch } from './client'

/** Agrégats globaux de la plateforme pour le tableau de bord admin (SF-97b). */
export interface AdminStats {
  users: number
  learners: number
  instructors: number
  admins: number
  roadmaps: number
  nodes: number
  lessons: number
  quizQuestions: number
  examQuestions: number
  masteryBanks: number
  finalChallenges: number
}

/** GET /api/v1/admin/stats — réservé ADMIN. */
export function getAdminStats(): Promise<AdminStats> {
  return apiFetch<AdminStats>('GET', '/admin/stats')
}

/** Rôles applicatifs (cf. RoleCode côté back). */
export const ALL_ROLES = ['LEARNER', 'INSTRUCTOR', 'ADMIN'] as const
export type Role = (typeof ALL_ROLES)[number]

/** Utilisateur vu par l'administration (profil IAM). */
export interface AdminUser {
  id: string
  email: string
  displayName: string
  enabled: boolean
  roles: string[]
}

/** GET /api/v1/admin/users — liste complète (filtrage/recherche côté client). */
export function listUsers(): Promise<AdminUser[]> {
  return apiFetch<AdminUser[]>('GET', '/admin/users')
}

/** PUT /api/v1/admin/users/{id}/roles — remplace l'ensemble des rôles. */
export function changeUserRoles(id: string, roles: string[]): Promise<AdminUser> {
  return apiFetch<AdminUser>('PUT', `/admin/users/${id}/roles`, { roles })
}

/** PATCH /api/v1/admin/users/{id}/status — active ou désactive un compte. */
export function setUserEnabled(id: string, enabled: boolean): Promise<AdminUser> {
  return apiFetch<AdminUser>('PATCH', `/admin/users/${id}/status`, { enabled })
}

/**
 * POST /api/v1/admin/users/{id}/reset-progression — efface toute la progression (inscriptions,
 * avancement, séries, XP, badges, tentatives). Action destructive, irréversible.
 */
export function resetProgression(id: string): Promise<void> {
  return apiFetch<void>('POST', `/admin/users/${id}/reset-progression`)
}

/** Une ligne du rapport d'import : résultat d'une ressource (SF-98a). */
export interface ImportReportEntry {
  type: string
  ref: string | null
  status: 'ok' | 'error'
  message: string | null
}

/** Rapport d'un import de parcours (orchestrateur back SF-98a). */
export interface ImportReport {
  slug: string | null
  imported: number
  failed: number
  entries: ImportReportEntry[]
}

/**
 * POST /api/v1/admin/import/parcours — importe un parcours complet depuis un bundle JSON
 * (roadmap + contenus + quiz + défis + final-challenges + maîtrises + pratiques + examens).
 * Renvoie toujours un rapport (200) ; les échecs par ressource y figurent.
 */
export function importParcours(bundle: unknown): Promise<ImportReport> {
  return apiFetch<ImportReport>('POST', '/admin/import/parcours', bundle)
}

/**
 * Dry-run : valide le bundle sans rien écrire en base (cohérence, graphes, typographie).
 * Même forme de rapport ({@code imported} = ressources valides, {@code failed} = problèmes).
 */
export function validateParcours(bundle: unknown): Promise<ImportReport> {
  return apiFetch<ImportReport>('POST', '/admin/import/parcours?dryRun=true', bundle)
}

export type SystemHealth = 'UP' | 'DOWN' | 'UNKNOWN'

/**
 * Statut système via l'actuator public `/actuator/health` (hors préfixe /api/v1).
 * Ne lève jamais : toute erreur réseau devient « UNKNOWN ».
 */
export async function getSystemHealth(): Promise<SystemHealth> {
  try {
    const res = await fetch('/actuator/health')
    if (!res.ok) return 'DOWN'
    const json = (await res.json()) as { status?: string }
    return json.status === 'UP' ? 'UP' : 'DOWN'
  } catch {
    return 'UNKNOWN'
  }
}
