import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import { useToasts } from '../../components/toast/toastStore'
import {
  getAnalyticsRoadmaps,
  getAnalyticsExams,
  getAnalyticsLearners,
  getAnalyticsFailedQuestions,
  type RoadmapAnalytics,
  type ExamAnalytics,
  type LearnerAnalytics,
  type FailedQuestion,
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
  const [failed, setFailed] = useState<FailedQuestion[] | null>(null)

  useEffect(() => {
    Promise.all([
      getAnalyticsRoadmaps(),
      getAnalyticsExams(),
      getAnalyticsLearners(),
      getAnalyticsFailedQuestions(),
    ])
      .then(([r, e, l, f]) => {
        setRoadmaps(r)
        setExams(e)
        setLearners(l)
        setFailed(f)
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

      <Card title="Questions les plus ratées">
        <p className={styles.intro}>
          Questions de quiz au plus fort taux d'échec (≥ 3 réponses enregistrées). Utile pour repérer
          un énoncé ambigu ou une notion mal expliquée.
        </p>
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th className={styles.left}>Question</th>
                <th className={styles.left}>Quiz</th>
                <th>Réponses</th>
                <th>Échecs</th>
                <th>Taux d'échec</th>
              </tr>
            </thead>
            <tbody>
              {failed?.map((q, i) => (
                <tr key={`${q.quizTitle}-${i}`}>
                  <td className={styles.left}>{q.prompt}</td>
                  <td className={styles.left}>{q.quizTitle}</td>
                  <td>{q.attempts}</td>
                  <td>{q.failures}</td>
                  <td data-warn={q.failureRate >= 0.5}>{pct(q.failureRate * 100)}</td>
                </tr>
              ))}
              {failed && failed.length === 0 && (
                <tr>
                  <td colSpan={5} className={styles.empty}>
                    Pas encore assez de réponses enregistrées.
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
