import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import { useToasts } from '../../components/toast/toastStore'
import {
  getAnalyticsRoadmaps,
  getAnalyticsExams,
  getAnalyticsLearners,
  type RoadmapAnalytics,
  type ExamAnalytics,
  type LearnerAnalytics,
} from '../../api/admin'
import styles from './AdminAnalytics.module.css'

const pct = (v: number) => `${Math.round(v)} %`

/**
 * Tableaux de bord analytiques admin (SF-100). Trois vues en lecture seule : par parcours
 * (inscriptions, progression, complétions, abandons), par examen (tentatives, taux de réussite,
 * score moyen) et par apprenant (parcours suivis, maîtrises acquises).
 */
export function AdminAnalytics() {
  const toasts = useToasts()
  const [roadmaps, setRoadmaps] = useState<RoadmapAnalytics[] | null>(null)
  const [exams, setExams] = useState<ExamAnalytics[] | null>(null)
  const [learners, setLearners] = useState<LearnerAnalytics[] | null>(null)

  useEffect(() => {
    Promise.all([getAnalyticsRoadmaps(), getAnalyticsExams(), getAnalyticsLearners()])
      .then(([r, e, l]) => {
        setRoadmaps(r)
        setExams(e)
        setLearners(l)
      })
      .catch(() => toasts.push('danger', 'Impossible de charger les statistiques.'))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <div className={styles.wrap}>
      <Card title="Par parcours">
        <p className={styles.intro}>Inscriptions, progression moyenne, complétions et abandons (inactifs &gt; 30 j).</p>
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th className={styles.left}>Parcours</th>
                <th>Inscrits</th>
                <th>Progression moy.</th>
                <th>Terminés</th>
                <th>Abandons</th>
              </tr>
            </thead>
            <tbody>
              {roadmaps?.map((r) => (
                <tr key={r.slug}>
                  <td className={styles.left}>
                    {r.title}
                    {r.certification && <span className={styles.badge}>certif</span>}
                  </td>
                  <td>{r.enrollments}</td>
                  <td>{pct(r.avgProgress)}</td>
                  <td>{r.completed}</td>
                  <td data-warn={r.dropouts > 0}>{r.dropouts}</td>
                </tr>
              ))}
              {roadmaps && roadmaps.every((r) => r.enrollments === 0) && (
                <tr>
                  <td colSpan={5} className={styles.empty}>
                    Aucune inscription pour l'instant.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </Card>

      <Card title="Par examen blanc">
        <p className={styles.intro}>Tentatives soumises, taux de réussite et score moyen.</p>
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th className={styles.left}>Examen</th>
                <th>Tentatives</th>
                <th>Réussites</th>
                <th>Taux de réussite</th>
                <th>Score moyen</th>
              </tr>
            </thead>
            <tbody>
              {exams?.map((e) => (
                <tr key={e.title}>
                  <td className={styles.left}>{e.title}</td>
                  <td>{e.attempts}</td>
                  <td>{e.passed}</td>
                  <td>{e.attempts > 0 ? pct(e.passRate * 100) : '—'}</td>
                  <td>{e.attempts > 0 ? pct(e.avgScorePct) : '—'}</td>
                </tr>
              ))}
              {exams && exams.every((e) => e.attempts === 0) && (
                <tr>
                  <td colSpan={5} className={styles.empty}>
                    Aucune tentative d'examen pour l'instant.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </Card>

      <Card title="Par apprenant">
        <p className={styles.intro}>Parcours suivis, progression moyenne et épreuves de maîtrise acquises (200 max).</p>
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th className={styles.left}>Apprenant</th>
                <th>Parcours</th>
                <th>Progression moy.</th>
                <th>Maîtrises acquises</th>
              </tr>
            </thead>
            <tbody>
              {learners?.map((l) => (
                <tr key={l.displayName}>
                  <td className={styles.left}>{l.displayName}</td>
                  <td>{l.enrollments}</td>
                  <td>{pct(l.avgProgress)}</td>
                  <td>{l.masteryPassed}</td>
                </tr>
              ))}
              {learners && learners.length === 0 && (
                <tr>
                  <td colSpan={4} className={styles.empty}>
                    Aucun apprenant pour l'instant.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  )
}
