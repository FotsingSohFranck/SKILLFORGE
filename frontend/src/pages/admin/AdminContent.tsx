import { useMemo, useRef, useState } from 'react'
import { Card } from '../../components/Card'
import { Button } from '../../components/Button'
import { useToasts } from '../../components/toast/toastStore'
import { importParcours, validateParcours, type ImportReport } from '../../api/admin'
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

/**
 * Gabarit minimal d'un bundle d'import, valide au regard du validateur back (roadmap STANDARD +
 * 1 phase + 1 nœud + 1 leçon + 1 quiz avec une bonne réponse). Sert d'exemple téléchargeable : il
 * illustre la structure attendue et peut être importé tel quel (en dry-run) sans erreur. Les listes
 * d'évaluations avancées (défis, Final Challenges, maîtrise, pratiques, examens) sont laissées vides.
 */
const EXAMPLE_BUNDLE = {
  roadmap: {
    slug: 'exemple-parcours',
    title: "Parcours d'exemple",
    summary: "Modèle minimal illustrant la structure d'un bundle d'import SkillForge.",
    kind: 'STANDARD',
    position: 999,
    phases: [{ title: 'Fondations', position: 1 }],
    nodes: [
      {
        slug: 'exemple-noeud',
        title: 'Premier nœud',
        summary: "Un nœud d'exemple rattaché à la phase « Fondations ».",
        phase: 'Fondations',
        importance: 'CORE',
        estimatedMinutes: 30,
        position: 1,
        examDomains: [],
      },
    ],
    edges: [],
  },
  contents: [
    {
      node: 'exemple-noeud',
      lessons: [
        {
          slug: 'intro',
          title: 'Introduction',
          position: 1,
          sections: [
            { type: 'TEXT', position: 1, title: 'Bienvenue', body: 'Contenu de la leçon en **Markdown**.' },
            { type: 'QUIZ', position: 2, quizRef: 'quiz-exemple' },
          ],
        },
      ],
    },
  ],
  quizzes: [
    {
      ref: 'quiz-exemple',
      node: 'exemple-noeud',
      lesson: 'intro',
      title: "Quiz d'exemple",
      description: 'Vérifie la compréhension de la leçon.',
      questions: [
        {
          type: 'SINGLE',
          prompt: 'Quelle option est correcte ?',
          justification: "L'option B est la bonne réponse.",
          position: 1,
          options: [
            { label: 'Option A', correct: false, position: 1 },
            { label: 'Option B', correct: true, position: 2 },
          ],
        },
      ],
    },
  ],
  challenges: [],
  finalChallenges: [],
  masteryTests: [],
  practicals: [],
  exams: [],
}

/** Déclenche le téléchargement du gabarit d'exemple comme fichier JSON. */
function downloadExample() {
  const blob = new Blob([JSON.stringify(EXAMPLE_BUNDLE, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'bundle-exemple.json'
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
}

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
  const [running, setRunning] = useState<'import' | 'validate' | null>(null)
  const [report, setReport] = useState<ImportReport | null>(null)
  const [mode, setMode] = useState<'import' | 'validate'>('import')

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

  const run = async (dryRun: boolean) => {
    let bundle: unknown
    try {
      bundle = JSON.parse(raw)
    } catch {
      toasts.push('danger', 'JSON invalide : vérifiez le bundle.')
      return
    }
    const kind = dryRun ? 'validate' : 'import'
    setRunning(kind)
    setReport(null)
    try {
      const result = dryRun ? await validateParcours(bundle) : await importParcours(bundle)
      setReport(result)
      setMode(kind)
      if (result.failed === 0) {
        toasts.push(
          'success',
          dryRun
            ? `Bundle valide : ${result.imported} ressource(s) contrôlée(s)${result.slug ? ` — ${result.slug}` : ''}.`
            : `${result.imported} ressource(s) importée(s)${result.slug ? ` — ${result.slug}` : ''}.`,
        )
      } else {
        toasts.push(
          'danger',
          dryRun
            ? `${result.failed} problème(s) de validation détecté(s).`
            : `${result.failed} ressource(s) en échec sur ${result.imported + result.failed}.`,
        )
      }
    } catch (err) {
      toasts.push(
        'danger',
        err instanceof ApiError ? err.message : dryRun ? 'Échec de la validation.' : "Échec de l'import.",
      )
    } finally {
      setRunning(null)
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
          {/* Input natif masqué, déclenché par un bouton charté (le rendu par défaut du navigateur
              ne respecte pas la charte). */}
          <input
            ref={fileRef}
            type="file"
            accept="application/json,.json"
            className={styles.hiddenFile}
            onChange={(e) => onFile(e.target.files?.[0])}
            disabled={running !== null}
            aria-label="Fichier bundle JSON"
          />
          <Button
            variant="secondary"
            size="sm"
            type="button"
            onClick={() => fileRef.current?.click()}
            disabled={running !== null}
          >
            Choisir un fichier…
          </Button>
          <Button variant="ghost" size="sm" type="button" onClick={downloadExample}>
            Télécharger un exemple
          </Button>
          {raw && (
            <span className={styles.fileInfo}>
              {fileName ? `${fileName} · ` : ''}
              {sizeKo} Ko
              <button type="button" className={styles.clear} onClick={clearFile} disabled={running !== null}>
                retirer
              </button>
            </span>
          )}
        </div>

        <p className={styles.legend}>
          Le bundle regroupe, en un seul JSON&nbsp;: <code>roadmap</code> (parcours, phases, nœuds,
          arêtes), <code>contents</code> (leçons et sections), <code>quizzes</code>, et les évaluations
          optionnelles (<code>challenges</code>, <code>finalChallenges</code>, <code>masteryTests</code>,
          <code>practicals</code>, <code>exams</code>). Le fichier d'exemple fournit un gabarit minimal
          valide à adapter.
        </p>

        {!fileName && (
          <textarea
            className={styles.textarea}
            placeholder="…ou collez ici le JSON du bundle"
            value={raw}
            onChange={(e) => {
              setRaw(e.target.value)
              setReport(null)
            }}
            disabled={running !== null}
            spellCheck={false}
          />
        )}

        <div className={styles.actions}>
          <Button
            variant="secondary"
            onClick={() => run(true)}
            disabled={running !== null || !raw.trim()}
          >
            {running === 'validate' ? 'Validation…' : 'Valider (sans importer)'}
          </Button>
          <Button variant="primary" onClick={() => run(false)} disabled={running !== null || !raw.trim()}>
            {running === 'import' ? 'Import en cours…' : 'Importer'}
          </Button>
        </div>
        <p className={styles.hint}>
          « Valider » contrôle le bundle (cohérence, graphes, typographie) <strong>sans rien écrire</strong> en base.
        </p>
      </Card>

      {report && (
        <Card title={mode === 'validate' ? 'Rapport de validation' : "Rapport d'import"}>
          <div className={styles.summary} data-status={report.failed === 0 ? 'ok' : 'error'}>
            <span className={styles.summaryMain}>
              {report.failed === 0
                ? mode === 'validate'
                  ? `✓ Bundle valide — ${report.imported} ressource(s) contrôlée(s)`
                  : `✓ ${report.imported} ressource(s) importée(s)`
                : mode === 'validate'
                  ? `⚠ ${report.failed} problème(s) de validation`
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
