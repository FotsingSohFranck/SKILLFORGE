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
