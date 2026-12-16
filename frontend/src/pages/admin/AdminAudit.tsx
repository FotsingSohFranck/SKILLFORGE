import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import { useToasts } from '../../components/toast/toastStore'
import { getAuditLog, type AdminAuditEntry } from '../../api/admin'
import styles from './AdminAudit.module.css'

const statusClass = (s: number) => {
  if (s >= 500) return styles.err
  if (s >= 400) return styles.warn
  if (s >= 200 && s < 300) return styles.okStatus
  return ''
}

const fmt = (iso: string) => {
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleString('fr-FR')
}

/**
 * Journal d'audit des actions d'administration (SF-101). Lecture seule : chaque requête mutante sur
 * /api/v1/admin/** est tracée (acteur, méthode, chemin, statut, horodatage).
 */
export function AdminAudit() {
  const toasts = useToasts()
  const [entries, setEntries] = useState<AdminAuditEntry[] | null>(null)

  useEffect(() => {
    getAuditLog(200)
      .then(setEntries)
      .catch(() => toasts.push('danger', "Impossible de charger le journal d'audit."))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <Card title="Journal d'audit">
      <p className={styles.intro}>
        Actions d'administration mutantes (création, modification, suppression) sur l'API. 200
        entrées les plus récentes.
      </p>
      <div className={styles.tableWrap}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th className={styles.left}>Date</th>
              <th className={styles.left}>Acteur</th>
              <th>Méthode</th>
              <th className={styles.left}>Chemin</th>
              <th>Statut</th>
            </tr>
          </thead>
          <tbody>
            {entries?.map((e, i) => (
              <tr key={i}>
                <td className={styles.left}>{fmt(e.createdAt)}</td>
                <td className={styles.left}>{e.actorEmail ?? e.actorName ?? '—'}</td>
                <td>
                  <span className={styles.method}>{e.method}</span>
                </td>
                <td className={styles.left}>
                  <code className={styles.path}>{e.path}</code>
                </td>
                <td className={statusClass(e.status)}>{e.status}</td>
              </tr>
            ))}
            {entries && entries.length === 0 && (
              <tr>
                <td colSpan={5} className={styles.empty}>
                  Aucune action enregistrée pour l'instant.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </Card>
  )
}
