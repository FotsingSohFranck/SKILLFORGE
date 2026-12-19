import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import { Button } from '../../components/Button'
import { useToasts } from '../../components/toast/toastStore'
import { getReports, updateReportStatus, type ModerationReport } from '../../api/admin'
import { ApiError } from '../../api/types'
import styles from './AdminModeration.module.css'

const FILTERS: { value: string; label: string }[] = [
  { value: 'OPEN', label: 'À traiter' },
  { value: 'RESOLVED', label: 'Traités' },
  { value: 'DISMISSED', label: 'Rejetés' },
  { value: '', label: 'Tous' },
]

const STATUS_LABEL: Record<string, string> = {
  OPEN: 'À traiter',
  RESOLVED: 'Traité',
  DISMISSED: 'Rejeté',
}

/**
 * File de modération des signalements d'apprenants « question erronée » (SF-101c). Liste filtrable
 * par statut ; chaque signalement ouvert peut être marqué traité (fondé) ou rejeté (non fondé).
 */
export function AdminModeration() {
  const toasts = useToasts()
  const [filter, setFilter] = useState('OPEN')
  const [reports, setReports] = useState<ModerationReport[] | null>(null)
  const [busy, setBusy] = useState<string | null>(null)

  const load = (status: string) => {
    setReports(null)
    getReports(status)
      .then(setReports)
      .catch(() => toasts.push('danger', 'Impossible de charger les signalements.'))
  }

  useEffect(() => {
    load(filter)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filter])

  const act = async (r: ModerationReport, status: 'RESOLVED' | 'DISMISSED') => {
    setBusy(r.id)
    try {
      await updateReportStatus(r.id, status)
      toasts.push('success', status === 'RESOLVED' ? 'Signalement traité.' : 'Signalement rejeté.')
      // Retire l'item si le filtre courant ne le contient plus, sinon met à jour son statut.
      setReports((rs) =>
        rs
          ? filter && filter !== status
            ? rs.filter((x) => x.id !== r.id)
            : rs.map((x) => (x.id === r.id ? { ...x, status } : x))
          : rs,
      )
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : 'Action impossible.')
    } finally {
      setBusy(null)
    }
  }

  return (
    <div className={styles.wrap}>
      <Card title="Signalements de questions">
        <p className={styles.intro}>
          Questions signalées par les apprenants comme potentiellement erronées. Marquez « traité »
          si le signalement est fondé (correction à prévoir), ou « rejeté » sinon.
        </p>
        <div className={styles.filters} role="tablist" aria-label="Filtrer par statut">
          {FILTERS.map((f) => (
            <button
              key={f.value || 'all'}
              type="button"
              className={[styles.filter, filter === f.value ? styles.filterActive : ''].filter(Boolean).join(' ')}
              onClick={() => setFilter(f.value)}
              aria-pressed={filter === f.value}
            >
              {f.label}
            </button>
          ))}
        </div>
      </Card>

      {reports === null ? (
        <Card title="Chargement…">Lecture des signalements…</Card>
      ) : reports.length === 0 ? (
        <Card title="Aucun signalement">Rien à afficher pour ce filtre.</Card>
      ) : (
        reports.map((r) => (
          <Card key={r.id} title={r.quizTitle}>
            <p className={styles.prompt}>{r.questionPrompt}</p>
            <p className={styles.reason}>
              <span className={styles.reasonLabel}>Motif :</span> {r.reason}
            </p>
            <div className={styles.meta}>
              <span>
                Signalé par <strong>{r.reporterName}</strong>
                {r.createdAt ? ` · ${new Date(r.createdAt).toLocaleDateString('fr-FR')}` : ''}
              </span>
              <span className={styles.status} data-status={r.status}>
                {STATUS_LABEL[r.status] ?? r.status}
              </span>
            </div>
            {r.status === 'OPEN' && (
              <div className={styles.actions}>
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => void act(r, 'DISMISSED')}
                  disabled={busy === r.id}
                >
                  Rejeter
                </Button>
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => void act(r, 'RESOLVED')}
                  disabled={busy === r.id}
                >
                  Marquer traité
                </Button>
              </div>
            )}
          </Card>
        ))
      )}
    </div>
  )
}
