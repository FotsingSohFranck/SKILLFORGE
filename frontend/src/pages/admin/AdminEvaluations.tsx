import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import { useToasts } from '../../components/toast/toastStore'
import { listRoadmaps } from '../../api/catalogue'
import { getInventory, type InventoryReport } from '../../api/admin'
import type { RoadmapSummary } from '../../api/types'
import { ApiError } from '../../api/types'
import styles from './AdminEvaluations.module.css'

/** Marque de disponibilité (✓ présent / — absent, mis en évidence). */
function Avail({ ok }: { ok: boolean }) {
  return (
    <span className={styles.avail} data-ok={ok}>
      {ok ? '✓' : '—'}
    </span>
  )
}

interface Tile {
  label: string
  value: number
  hint?: string
}

/**
 * Inventaire & couverture des évaluations (SF-99a-2). Sélecteur de parcours, totaux par type et
 * matrice de couverture par nœud (quiz / maîtrise / Final Challenge / pratique) mettant en évidence
 * les nœuds manquants. Lecture seule — consomme GET /admin/evaluations/inventory.
 */
export function AdminEvaluations() {
  const toasts = useToasts()
  const [roadmaps, setRoadmaps] = useState<RoadmapSummary[] | null>(null)
  const [slug, setSlug] = useState<string>('')
  const [report, setReport] = useState<InventoryReport | null>(null)
  const [loading, setLoading] = useState(false)

  // Chargement de la liste des parcours (sélecteur), sélection du premier par défaut.
  useEffect(() => {
    listRoadmaps()
      .then((list) => {
        setRoadmaps(list)
        if (list.length > 0) {
          setSlug(list[0].slug)
        }
      })
      .catch(() => toasts.push('danger', 'Impossible de charger la liste des parcours.'))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Chargement de l'inventaire à chaque changement de parcours.
  useEffect(() => {
    if (!slug) return
    setLoading(true)
    setReport(null)
    getInventory(slug)
      .then(setReport)
      .catch((err) =>
        toasts.push('danger', err instanceof ApiError ? err.message : "Impossible de charger l'inventaire."),
      )
      .finally(() => setLoading(false))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [slug])

  const t = report?.totals
  const tiles: Tile[] = t
    ? [
        { label: 'Nœuds', value: t.nodes },
        { label: 'Quiz', value: t.quizzes, hint: `${t.quizQuestions} questions` },
        { label: 'Maîtrises', value: t.masteryTests, hint: `${t.masteryCompetencies} compétences` },
        { label: 'Final Challenges', value: t.finalChallenges },
        { label: 'Pratiques', value: t.practicals },
        { label: 'Défis de code', value: t.codeChallenges },
        ...(report?.certification
          ? [{ label: 'Examens blancs', value: t.exams, hint: `${t.examQuestions} questions` }]
          : []),
      ]
    : []

  return (
    <div className={styles.wrap}>
      <Card title="Inventaire des évaluations">
        <p className={styles.intro}>
          Vue de supervision : disponibilité des évaluations par parcours et <strong>matrice de
          couverture</strong> par nœud (quiz, maîtrise, Final Challenge, pratique). Les manques sont
          mis en évidence. Chaque nœud et chaque examen est <strong>prévisualisable</strong> (↗, tel
          que vu par l'apprenant, dans un nouvel onglet).
        </p>
        <label className={styles.selectRow}>
          <span>Parcours</span>
          <select
            className={styles.select}
            value={slug}
            onChange={(e) => setSlug(e.target.value)}
            disabled={!roadmaps || loading}
          >
            {!roadmaps && <option>Chargement…</option>}
            {roadmaps?.map((r) => (
              <option key={r.slug} value={r.slug}>
                {r.title}
                {r.kind === 'CERTIFICATION' ? ' (certification)' : ''}
              </option>
            ))}
          </select>
        </label>
      </Card>

      {loading && <Card title="Chargement…">Lecture de l'inventaire…</Card>}

      {report && !loading && (
        <>
          <Card title={`Totaux — ${report.title}`}>
            <div className={styles.tiles}>
              {tiles.map((tile) => (
                <div key={tile.label} className={styles.tile}>
                  <span className={styles.tileValue}>{tile.value}</span>
                  <span className={styles.tileLabel}>{tile.label}</span>
                  {tile.hint && <span className={styles.tileHint}>{tile.hint}</span>}
                </div>
              ))}
            </div>

            <div className={styles.gaps}>
              <GapBadge label="sans quiz" count={t!.nodesWithoutQuiz} />
              <GapBadge label="sans maîtrise" count={t!.nodesWithoutMastery} />
              <GapBadge label="sans Final Challenge" count={t!.nodesWithoutFinalChallenge} />
            </div>
          </Card>

          <Card title="Couverture par nœud">
            <div className={styles.tableWrap}>
              <table className={styles.table}>
                <thead>
                  <tr>
                    <th className={styles.thNode}>Nœud</th>
                    <th>Quiz</th>
                    <th>Questions</th>
                    <th>Maîtrise</th>
                    <th>Compétences</th>
                    <th>Final Challenge</th>
                    <th>Pratique</th>
                    <th>Défis</th>
                  </tr>
                </thead>
                <tbody>
                  {report.nodes.map((n) => (
                    <tr key={n.nodeId} data-gap={!n.hasQuiz || !n.hasMastery || !n.hasFinalChallenge}>
                      <td className={styles.thNode}>
                        <a
                          className={styles.nodeTitle}
                          href={`/nodes/${n.nodeId}`}
                          target="_blank"
                          rel="noopener noreferrer"
                          title="Prévisualiser le nœud tel que vu par l'apprenant (nouvel onglet)"
                        >
                          {n.title} ↗
                        </a>
                        <code className={styles.nodeSlug}>{n.slug}</code>
                      </td>
                      <td data-miss={!n.hasQuiz}>{n.quizzes}</td>
                      <td>{n.quizQuestions}</td>
                      <td>
                        <Avail ok={n.hasMastery} />
                      </td>
                      <td>{n.masteryCompetencies}</td>
                      <td>
                        <Avail ok={n.hasFinalChallenge} />
                      </td>
                      <td>
                        <Avail ok={n.hasPractical} />
                      </td>
                      <td>{n.codeChallenges}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>

          {report.certification && report.exams.length > 0 && (
            <Card title="Examens blancs">
              <ul className={styles.examList}>
                {report.exams.map((e) => (
                  <li key={e.examId} className={styles.examItem}>
                    <a
                      className={styles.examLink}
                      href={`/exams/${e.examId}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      title="Prévisualiser l'examen tel que vu par l'apprenant (nouvel onglet)"
                    >
                      {e.title} ↗
                    </a>
                    <span className={styles.examCount}>{e.questions} question(s)</span>
                  </li>
                ))}
              </ul>
            </Card>
          )}
        </>
      )}
    </div>
  )
}

/** Pastille de manque : neutre si 0, mise en évidence sinon. */
function GapBadge({ label, count }: { label: string; count: number }) {
  return (
    <span className={styles.gapBadge} data-warn={count > 0}>
      {count} nœud(s) {label}
    </span>
  )
}
