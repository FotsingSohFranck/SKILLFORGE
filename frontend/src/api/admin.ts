import { apiFetch, uploadFile } from './client'
import type { Announcement } from './types'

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

// --- Inventaire des évaluations (SF-99a) ---

export interface InventoryTotals {
  nodes: number
  quizzes: number
  quizQuestions: number
  masteryTests: number
  masteryCompetencies: number
  finalChallenges: number
  practicals: number
  codeChallenges: number
  exams: number
  examQuestions: number
  nodesWithoutQuiz: number
  nodesWithoutMastery: number
  nodesWithoutFinalChallenge: number
}

export interface NodeCoverage {
  nodeId: string
  slug: string
  title: string
  position: number
  quizzes: number
  quizQuestions: number
  masteryTests: number
  masteryCompetencies: number
  codeChallenges: number
  hasQuiz: boolean
  hasMastery: boolean
  hasFinalChallenge: boolean
  hasPractical: boolean
}

export interface ExamSummary {
  examId: string
  title: string
  questions: number
}

export interface InventoryReport {
  slug: string
  title: string
  certification: boolean
  totals: InventoryTotals
  nodes: NodeCoverage[]
  exams: ExamSummary[]
}

/**
 * GET /api/v1/admin/evaluations/inventory?slug=… — inventaire + matrice de couverture d'un parcours
 * (totaux par type, disponibilité par nœud, examens). 404 si le parcours est introuvable.
 */
export function getInventory(slug: string): Promise<InventoryReport> {
  return apiFetch<InventoryReport>('GET', `/admin/evaluations/inventory?slug=${encodeURIComponent(slug)}`)
}

// --- Analytics admin (SF-100) ---

export interface RoadmapAnalytics {
  slug: string
  title: string
  certification: boolean
  enrollments: number
  avgProgress: number
  completed: number
  dropouts: number
}

export interface ExamAnalytics {
  title: string
  attempts: number
  passed: number
  passRate: number
  avgScorePct: number
}

export interface LearnerAnalytics {
  displayName: string
  enrollments: number
  avgProgress: number
  masteryPassed: number
}

export function getAnalyticsRoadmaps(): Promise<RoadmapAnalytics[]> {
  return apiFetch<RoadmapAnalytics[]>('GET', '/admin/analytics/roadmaps')
}

export function getAnalyticsExams(): Promise<ExamAnalytics[]> {
  return apiFetch<ExamAnalytics[]>('GET', '/admin/analytics/exams')
}

export function getAnalyticsLearners(): Promise<LearnerAnalytics[]> {
  return apiFetch<LearnerAnalytics[]>('GET', '/admin/analytics/learners')
}

export interface FailedQuestion {
  prompt: string
  quizTitle: string
  attempts: number
  failures: number
  failureRate: number
}

export function getAnalyticsFailedQuestions(): Promise<FailedQuestion[]> {
  return apiFetch<FailedQuestion[]>('GET', '/admin/analytics/failed-questions')
}

// --- File de modération des signalements (SF-101c) ---

export interface ModerationReport {
  id: string
  questionId: string
  questionPrompt: string
  quizTitle: string
  reporterName: string
  reason: string
  status: 'OPEN' | 'RESOLVED' | 'DISMISSED'
  createdAt: string | null
}

export function getReports(status?: string): Promise<ModerationReport[]> {
  const q = status ? `?status=${encodeURIComponent(status)}` : ''
  return apiFetch<ModerationReport[]>('GET', `/admin/moderation/reports${q}`)
}

export function updateReportStatus(
  id: string,
  status: 'RESOLVED' | 'DISMISSED',
): Promise<ModerationReport> {
  return apiFetch<ModerationReport>('PUT', `/admin/moderation/reports/${encodeURIComponent(id)}`, {
    status,
  })
}

// --- Journal d'audit admin (SF-101) ---

export interface AdminAuditEntry {
  createdAt: string
  actorEmail: string | null
  actorName: string | null
  method: string
  path: string
  status: number
}

export function getAuditLog(limit = 100): Promise<AdminAuditEntry[]> {
  return apiFetch<AdminAuditEntry[]>('GET', `/admin/audit?limit=${limit}`)
}

// --- Paramètres par défaut des épreuves de maîtrise (SF-101b) ---

export interface MasteryDefaults {
  masteryPerCompetency: number
  remediationBurst: number
  maxWrongFactor: number
}

export function getMasteryDefaults(): Promise<MasteryDefaults> {
  return apiFetch<MasteryDefaults>('GET', '/admin/evaluations/mastery-defaults')
}

export function updateMasteryDefaults(defaults: MasteryDefaults): Promise<MasteryDefaults> {
  return apiFetch<MasteryDefaults>('PUT', '/admin/evaluations/mastery-defaults', defaults)
}

// --- Images configurables (Lot C) ---

export interface MediaOverrideInfo {
  imageKey: string
  width: number
  height: number
  updatedAt: string
}

export function listMediaOverrides(): Promise<MediaOverrideInfo[]> {
  return apiFetch<MediaOverrideInfo[]>('GET', '/admin/media')
}

export function uploadMediaImage(key: string, file: File): Promise<MediaOverrideInfo> {
  // La clé peut contenir des « / » : on encode chaque segment mais pas les séparateurs.
  const encoded = key.split('/').map(encodeURIComponent).join('/')
  return uploadFile<MediaOverrideInfo>(`/admin/media/${encoded}`, file)
}

export function deleteMediaImage(key: string): Promise<void> {
  const encoded = key.split('/').map(encodeURIComponent).join('/')
  return apiFetch<void>('DELETE', `/admin/media/${encoded}`)
}

// --- Bannière d'annonce de la landing (Lot B) ---

export function getAnnouncement(): Promise<Announcement> {
  return apiFetch<Announcement>('GET', '/admin/announcement')
}

export function updateAnnouncement(a: Announcement): Promise<Announcement> {
  return apiFetch<Announcement>('PUT', '/admin/announcement', a)
}

// --- Barème XP / niveaux & badges (SF-101a) ---

export interface AdminLevel {
  code: string
  name: string
  minXp: number
  position: number
}

export function getLevels(): Promise<AdminLevel[]> {
  return apiFetch<AdminLevel[]>('GET', '/admin/gamification/levels')
}

export function updateLevel(code: string, name: string, minXp: number): Promise<AdminLevel> {
  return apiFetch<AdminLevel>('PUT', `/admin/gamification/levels/${encodeURIComponent(code)}`, { name, minXp })
}

export interface AdminBadge {
  code: string
  name: string
  ruleType: string
  ruleConfig: Record<string, unknown>
}

export function getBadges(): Promise<AdminBadge[]> {
  return apiFetch<AdminBadge[]>('GET', '/admin/gamification/badges')
}

export function updateBadge(
  code: string,
  name: string,
  ruleConfig: Record<string, unknown>,
): Promise<AdminBadge> {
  return apiFetch<AdminBadge>('PUT', `/admin/gamification/badges/${encodeURIComponent(code)}`, {
    name,
    ruleConfig,
  })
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
