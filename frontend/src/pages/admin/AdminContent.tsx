import { useMemo, useRef, useState } from 'react'
import { Card } from '../../components/Card'
import { Button } from '../../components/Button'
import { useToasts } from '../../components/toast/toastStore'
import { importParcours, type ImportReport } from '../../api/admin'
import { ApiError } from '../../api/types'
import styles from './AdminContent.module.css'

/** Libellés FR des types de ressources du rapport d'import. */
const TYPE_LABEL: Record<string, string> = {
  roadmap: 'Parcours',
  content: 'Contenu de nœud',
  quiz: 'Quiz',
  challenge: 'Défi de code',
  'final-challenge': 'Final Challenge',
  mastery: 'Épreuve de maîtrise',
  practical: 'Épreuve pratique',
  exam: 'Examen blanc',
}

const labelFor = (type: string) => TYPE_LABEL[type] ?? type

interface TypeCount {
  type: string
  ok: number
  error: number
}

/** Agrège le rapport par type de ressource (pour l'affichage synthétique). */
function countByType(report: ImportReport): TypeCount[] {
  const map = new Map<string, TypeCount>()
  for (const e of report.entries) {
    const c = map.get(e.type) ?? { type: e.type, ok: 0, error: 0 }
    if (e.status === 'error') c.error++
    else c.ok++
    map.set(e.type, c)
  }
  return [...map.values()]
}

/**
 * Écran d'import de contenu (SF-98a-3). Charge un bundle JSON de parcours (ou le colle), l'envoie
 * à l'orchestrateur back et affiche un rapport lisible (synthèse par type + détail des erreurs).
 */
export function AdminContent() {
  const toasts = useToasts()
  const fileRef = useRef<HTMLInputElement>(null)
  const [raw, setRaw] = useState('')
  const [fileName, setFileName] = useState<string | null>(null)
  const [running, setRunning] = useState(false)
  const [report, setReport] = useState<ImportReport | null>(null)

  const sizeKo = useMemo(() => (raw ? Math.round(new Blob([raw]).size / 1024) : 0), [raw])
  const errors = report ? report.entries.filter((e) => e.status === 'error') : []

  const onFile = async (file: File | undefined) => {
    if (!file) return
    const text = await file.text()
    setRaw(text)
    setFileName(file.name)
    setReport(null)
  }

  const clearFile = () => {
    setRaw('')
    setFileName(null)
    setReport(null)
    if (fileRef.current) fileRef.current.value = ''
  }

  const onImport = async () => {
    let bundle: unknown
    try {
      bundle = JSON.parse(raw)
    } catch {
      toasts.push('danger', 'JSON invalide : vérifiez le bundle.')
      return
    }
    setRunning(true)
    setReport(null)
    try {
      const result = await importParcours(bundle)
      setReport(result)
      if (result.failed === 0) {
        toasts.push('success', `${result.imported} ressource(s) importée(s)${result.slug ? ` — ${result.slug}` : ''}.`)
      } else {
        toasts.push('danger', `${result.failed} ressource(s) en échec sur ${result.imported + result.failed}.`)
      }
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : "Échec de l'import.")
    } finally {
      setRunning(false)
    }
  }

  return (
    <div className={styles.wrap}>
      <Card title="Import de contenu">
        <p className={styles.intro}>
          Importez un parcours complet à partir d'un <strong>bundle JSON</strong> (roadmap, contenus,
          quiz, défis, Final Challenges, épreuves de maîtrise, pratiques et examens). L'import est
          idempotent : réimporter met à jour sans dupliquer.
        </p>

        <div className={styles.controls}>
          <input
            ref={fileRef}
            type="file"
            accept="application/json,.json"
            className={styles.file}
            onChange={(e) => onFile(e.target.files?.[0])}
            disabled={running}
            aria-label="Fichier bundle JSON"
          />
          {raw && (
            <span className={styles.fileInfo}>
              {fileName ? `${fileName} · ` : ''}
              {sizeKo} Ko
              <button type="button" className={styles.clear} onClick={clearFile} disabled={running}>
                retirer
              </button>
            </span>
          )}
        </div>

        {!fileName && (
          <textarea
            className={styles.textarea}
            placeholder="…ou collez ici le JSON du bundle"
            value={raw}
            onChange={(e) => {
              setRaw(e.target.value)
              setReport(null)
            }}
            disabled={running}
            spellCheck={false}
          />
        )}

        <div className={styles.actions}>
          <Button variant="primary" onClick={onImport} disabled={running || !raw.trim()}>
            {running ? 'Import en cours…' : 'Importer'}
          </Button>
        </div>
      </Card>

      {report && (
        <Card title="Rapport d'import">
          <div className={styles.summary} data-status={report.failed === 0 ? 'ok' : 'error'}>
            <span className={styles.summaryMain}>
              {report.failed === 0
                ? `✓ ${report.imported} ressource(s) importée(s)`
                : `⚠ ${report.failed} en échec sur ${report.imported + report.failed}`}
            </span>
            {report.slug && <span className={styles.slug}>{report.slug}</span>}
          </div>

          <ul className={styles.byType}>
            {countByType(report).map((c) => (
              <li key={c.type} className={styles.typeRow}>
                <span className={styles.typeName}>{labelFor(c.type)}</span>
                <span className={styles.typeOk}>{c.ok} ok</span>
                {c.error > 0 && <span className={styles.typeErr}>{c.error} erreur(s)</span>}
              </li>
            ))}
          </ul>

          {errors.length > 0 && (
            <div className={styles.errorsBlock}>
              <h3 className={styles.errorsTitle}>Erreurs ({errors.length})</h3>
              <ul className={styles.errorList}>
                {errors.map((e, i) => (
                  <li key={`${e.type}-${e.ref}-${i}`} className={styles.errorItem}>
                    <span className={styles.errorType}>{labelFor(e.type)}</span>
                    {e.ref && <code className={styles.errorRef}>{e.ref}</code>}
                    <span className={styles.errorMsg}>{e.message}</span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </Card>
      )}
    </div>
  )
}
