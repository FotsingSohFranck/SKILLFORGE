import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import {
  getAdminStats,
  getSystemHealth,
  type AdminStats,
  type SystemHealth,
} from '../../api/admin'
import styles from './AdminDashboard.module.css'

type Group = { title: string; tiles: { label: string; value: number }[] }

function groups(s: AdminStats): Group[] {
  return [
    {
      title: 'Utilisateurs',
      tiles: [
        { label: 'Comptes', value: s.users },
        { label: 'Apprenants', value: s.learners },
        { label: 'Instructeurs', value: s.instructors },
        { label: 'Administrateurs', value: s.admins },
      ],
    },
    {
      title: 'Contenu',
      tiles: [
        { label: 'Parcours', value: s.roadmaps },
        { label: 'Nœuds', value: s.nodes },
        { label: 'Leçons', value: s.lessons },
      ],
    },
    {
      title: 'Évaluations',
      tiles: [
        { label: 'Questions quiz', value: s.quizQuestions },
        { label: "Questions d'examens", value: s.examQuestions },
        { label: 'Banques de maîtrise', value: s.masteryBanks },
        { label: 'Final Challenges', value: s.finalChallenges },
      ],
    },
  ]
}

const HEALTH_LABEL: Record<SystemHealth, string> = {
  UP: 'Opérationnel',
  DOWN: 'Hors service',
  UNKNOWN: 'Indéterminé',
}

/** Tableau de bord admin (SF-97b) : compteurs globaux + statut système. */
export function AdminDashboard() {
  const [stats, setStats] = useState<AdminStats | null>(null)
  const [health, setHealth] = useState<SystemHealth | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    getAdminStats()
      .then((s) => active && setStats(s))
      .catch(() => active && setError('Impossible de charger les statistiques.'))
    getSystemHealth().then((h) => active && setHealth(h))
    return () => {
      active = false
    }
  }, [])

  if (error) {
    return (
      <Card title="Tableau de bord">
        <p className={styles.error}>{error}</p>
      </Card>
    )
  }

  return (
    <div>
      <Card title="Statut système">
        {health === null ? (
          <p className={styles.muted}>Vérification…</p>
        ) : (
          <div className={styles.healthRow}>
            <span className={styles.healthDot} data-status={health} aria-hidden="true" />
            <span className={styles.healthLabel}>{HEALTH_LABEL[health]}</span>
            <span className={styles.muted}>API &amp; base de données</span>
          </div>
        )}
      </Card>

      {stats === null ? (
        <p className={styles.muted}>Chargement des compteurs…</p>
      ) : (
        groups(stats).map((group) => (
          <section key={group.title} className={styles.section}>
            <h2 className={styles.sectionTitle}>{group.title}</h2>
            <ul className={styles.tiles}>
              {group.tiles.map((tile) => (
                <li key={tile.label} className={styles.tile}>
                  <span className={styles.value}>{tile.value.toLocaleString('fr-FR')}</span>
                  <span className={styles.label}>{tile.label}</span>
                </li>
              ))}
            </ul>
          </section>
        ))
      )}
    </div>
  )
}
