import { useEffect, useRef, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import {
  type MasteryAnswer,
  type MasterySession,
  type MasteryStep,
  answerMastery,
  startMastery,
} from '../api/mastery'
import { listNodeLessons } from '../api/catalogue'
import { ApiError, type Lesson } from '../api/types'
import { Button } from '../components/Button'
import { LessonsDrawer } from '../components/LessonsDrawer'
import { ChallengeIntro } from '../challenge/intro/ChallengeIntro'
import styles from './MasteryPage.module.css'

type Phase = 'loading' | 'error' | 'intro' | 'briefing' | 'playing' | 'result'

const DIFFICULTY_LABEL: Record<number, string> = { 1: 'Fondamentaux', 2: 'Intermédiaire', 3: 'Expert' }

export function MasteryPage() {
  const { nodeId = '' } = useParams()
  const navigate = useNavigate()
  const [phase, setPhase] = useState<Phase>('loading')
  const [session, setSession] = useState<MasterySession | null>(null)
  const [step, setStep] = useState<MasteryStep | null>(null)
  const [selected, setSelected] = useState<number[]>([])
  const [feedback, setFeedback] = useState<MasteryAnswer | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [lessons, setLessons] = useState<Lesson[] | null>(null)
  const [showLessons, setShowLessons] = useState(false)
  const started = useRef(false)

  useEffect(() => {
    if (started.current) return
    started.current = true
    startMastery(nodeId)
      .then((s) => {
        setSession(s)
        setStep(s.step)
        // Nouvelle tentative : on joue d'abord la cinématique d'entrée (SF-93) avant le briefing.
        setPhase(s.step.question ? 'intro' : 'result')
      })
      .catch((e) => {
        setError(e instanceof ApiError ? e.message : 'Épreuve indisponible pour ce nœud.')
        setPhase('error')
      })
  }, [nodeId])

  const question = step?.question ?? null
  const isMulti = question?.type === 'MULTI'

  function toggle(i: number) {
    if (feedback) return
    if (isMulti) {
      setSelected((prev) => (prev.includes(i) ? prev.filter((x) => x !== i) : [...prev, i]))
    } else {
      setSelected([i])
    }
  }

  function validate() {
    if (!session || selected.length === 0 || feedback || submitting) return
    setSubmitting(true)
    answerMastery(session.attemptId, selected)
      .then((ans) => setFeedback(ans))
      .catch((e) => {
        setError(e instanceof ApiError ? e.message : 'Envoi impossible.')
        setPhase('error')
      })
      .finally(() => setSubmitting(false))
  }

  function next() {
    if (!feedback) return
    const ns = feedback.next
    setStep(ns)
    setSelected([])
    setFeedback(null)
    if (!ns.question) setPhase('result')
  }

  // Consultation des cours du nœud sans quitter l'épreuve (chargement paresseux).
  function openLessons() {
    setShowLessons(true)
    if (lessons === null) {
      listNodeLessons(nodeId)
        .then(setLessons)
        .catch(() => setLessons([]))
    }
  }

  if (phase === 'loading') {
    return (
      <div className={styles.shell}>
        <div className={styles.center}>Préparation de l’épreuve…</div>
      </div>
    )
  }

  if (phase === 'error') {
    return (
      <div className={styles.shell}>
        <div className={styles.center}>
          <p className={styles.errorMsg}>{error}</p>
          <Button variant="secondary" onClick={() => navigate(`/nodes/${nodeId}`)}>
            Retour au nœud
          </Button>
        </div>
      </div>
    )
  }

  if (phase === 'intro' && session) {
    return (
      <ChallengeIntro
        concept={session.introConcept}
        title={session.title}
        mode="FORMATIF"
        onEnter={() => setPhase('briefing')}
      />
    )
  }

  if (phase === 'briefing' && session) {
    return (
      <div className={styles.shell}>
        <div className={styles.briefing}>
          <p className={styles.kicker}>Épreuve de maîtrise</p>
          <h1 className={styles.title}>{session.title}</h1>
          {session.objective && <p className={styles.objective}>{session.objective}</p>}
          <div className={styles.rules}>
            <p>
              Atteindre la maîtrise demande environ <strong>{session.passTarget}</strong> bonnes
              réponses sur le chemin sans faute. Chaque erreur ouvre de la remédiation : plus on se
              trompe, plus l’épreuve est longue. La maîtrise se gagne compétence par compétence, en
              difficulté croissante.
            </p>
          </div>
          <div className={styles.chips}>
            {session.competencies.map((c) => (
              <span key={c.key} className={styles.chip}>
                {c.label}
              </span>
            ))}
          </div>
          <div className={styles.actions}>
            <Button variant="ghost" onClick={() => navigate(`/nodes/${nodeId}`)}>
              Plus tard
            </Button>
            <Button onClick={() => setPhase('playing')}>Commencer l’épreuve</Button>
          </div>
        </div>
      </div>
    )
  }

  if (phase === 'result' && step) {
    const passed = step.status === 'PASSED'
    return (
      <div className={styles.shell}>
        <div className={styles.result}>
          <p className={styles.kicker}>{session?.title}</p>
          <h1 className={`${styles.verdict} ${passed ? styles.ok : styles.ko}`}>
            {passed ? 'Maîtrise atteinte' : 'Épreuve non validée'}
          </h1>
          <p className={styles.verdictSub}>
            {passed
              ? 'Toutes les compétences du nœud sont maîtrisées, en difficulté croissante.'
              : 'Le budget d’erreurs a été dépassé. Révise les points faibles puis retente.'}
          </p>
          <div className={styles.stats}>
            <div className={styles.stat}>
              <span className={styles.statValue}>{step.served}</span>
              <span className={styles.statLabel}>questions vues</span>
            </div>
            <div className={styles.stat}>
              <span className={styles.statValue}>{step.correctTotal}</span>
              <span className={styles.statLabel}>bonnes réponses</span>
            </div>
            <div className={styles.stat}>
              <span className={styles.statValue}>{step.wrongTotal}</span>
              <span className={styles.statLabel}>erreurs</span>
            </div>
            <div className={styles.stat}>
              <span className={styles.statValue}>{Math.round(step.masteryProgress * 100)}%</span>
              <span className={styles.statLabel}>maîtrise</span>
            </div>
          </div>
          {step.competencyProgress.length > 0 && (
            <div className={styles.breakdown}>
              <h2 className={styles.breakdownTitle}>Maîtrise par compétence</h2>
              <ul className={styles.compList}>
                {step.competencyProgress.map((cp) => {
                  const label =
                    session?.competencies.find((c) => c.key === cp.competency)?.label ?? cp.competency
                  const full = cp.totalTiers > 0 && cp.masteredTiers >= cp.totalTiers
                  const ratio = cp.totalTiers > 0 ? cp.masteredTiers / cp.totalTiers : 0
                  return (
                    <li key={cp.competency} className={styles.compRow} data-full={full}>
                      <span className={styles.compName}>{label}</span>
                      <span className={styles.compBar} aria-hidden="true">
                        <span className={styles.compFill} style={{ width: `${Math.round(ratio * 100)}%` }} />
                      </span>
                      <span className={styles.compTiers}>
                        {cp.masteredTiers}/{cp.totalTiers} paliers
                      </span>
                    </li>
                  )
                })}
              </ul>
            </div>
          )}
          <div className={styles.actions}>
            <Button onClick={() => navigate(`/nodes/${nodeId}`)}>Retour au nœud</Button>
          </div>
        </div>
      </div>
    )
  }

  // phase 'playing' — même arène immersive que le Final Challenge (stage + ambiance + scène en verre).
  if (!question || !step) return null
  const pct = Math.round(step.masteryProgress * 100)
  return (
    <div className={styles.stage} data-tone="neutral">
      <div className={styles.ambient} aria-hidden="true" />
      <div className={styles.frame}>
        <div className={styles.play} data-split={feedback ? 'true' : 'false'}>
          <header className={styles.topbar}>
            <button type="button" className={styles.quit} onClick={() => navigate(`/nodes/${nodeId}`)}>
              ← Quitter
            </button>
            <div className={styles.progress}>
              <div className={styles.progressTrack}>
                <span className={styles.progressFill} style={{ width: `${pct}%` }} />
              </div>
              <span className={styles.progressLabel}>
                Maîtrise {pct}% · {step.correctTotal} justes · {step.wrongTotal} erreurs
              </span>
            </div>
            <div className={styles.topRight}>
              <button type="button" className={styles.lessonsBtn} onClick={openLessons}>
                Consulter les cours
              </button>
            </div>
          </header>

          <div className={feedback ? `${styles.lane} ${styles.laneSplit}` : styles.lane}>
            <section className={styles.scene} aria-live="polite">
              <div className={styles.qmeta}>
                <span className={`${styles.badge} ${styles[`d${question.difficulty}`]}`}>
                  {DIFFICULTY_LABEL[question.difficulty] ?? `Niveau ${question.difficulty}`}
                </span>
                {question.remediation && <span className={styles.remedBadge}>Remédiation</span>}
                {isMulti && <span className={styles.multiHint}>Plusieurs réponses</span>}
              </div>

              <h2 className={styles.sceneTitle}>{question.prompt}</h2>
              {question.code && <pre className={styles.code}>{question.code}</pre>}

              <ul className={styles.choices}>
                {question.options.map((label, i) => {
                  const chosen = selected.includes(i)
                  const reveal = feedback != null
                  const cls = [
                    styles.choice,
                    chosen ? styles.choiceActive : '',
                    reveal && chosen ? (feedback!.correct ? styles.right : styles.wrong) : '',
                  ]
                    .filter(Boolean)
                    .join(' ')
                  return (
                    <li key={i}>
                      <button className={cls} onClick={() => toggle(i)} disabled={reveal}>
                        <span className={styles.marker}>{isMulti ? (chosen ? '☑' : '☐') : '○'}</span>
                        <span>{label}</span>
                      </button>
                    </li>
                  )
                })}
              </ul>

              {!feedback && (
                <div className={styles.actions}>
                  <Button onClick={validate} disabled={selected.length === 0 || submitting}>
                    {submitting ? 'Validation…' : 'Valider'}
                  </Button>
                </div>
              )}
            </section>

            {feedback && (
              <div className={styles.fbWrap}>
              <div className={styles.fbGlow} aria-hidden="true" />
              <aside
                className={`${styles.fbPanel} ${feedback.correct ? styles.fbOk : styles.fbKo}`}
                aria-live="polite"
              >
                <p className={styles.fbVerdict}>
                  {feedback.correct ? '✓ Bonne réponse' : '✗ Réponse incorrecte'}
                  {!feedback.graded && <span className={styles.fbRenfort}> · renfort (non noté)</span>}
                </p>
                {feedback.justification && <p className={styles.fbText}>{feedback.justification}</p>}
                {feedback.remediation && (
                  <p className={styles.fbRemed}>
                    <strong>À retenir :</strong> {feedback.remediation}
                  </p>
                )}
                <div className={styles.actions}>
                  <Button onClick={next}>
                    {feedback.next.question ? 'Continuer' : 'Voir le résultat'}
                  </Button>
                </div>
              </aside>
              </div>
            )}
          </div>
        </div>

        {showLessons && <LessonsDrawer lessons={lessons} onClose={() => setShowLessons(false)} />}
      </div>
    </div>
  )
}
