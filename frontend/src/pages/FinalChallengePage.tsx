import { useEffect, useRef, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import {
  type Attempt,
  type ChallengeMode,
  type DecisionReview,
  type GuidanceLevel,
  getCurrentAttempt,
  startChallenge,
  submitDecision,
} from '../api/challenge'
import { listNodeLessons } from '../api/catalogue'
import { ApiError, type Lesson } from '../api/types'
import { Button } from '../components/Button'
import { ChallengeIntro } from '../challenge/intro/ChallengeIntro'
import styles from './FinalChallengePage.module.css'

const MODE_LABEL: Record<ChallengeMode, string> = {
  FORMATIF: 'Mode formatif',
  CERTIFICATIF: 'Mode certificatif',
}

type Phase = 'loading' | 'error' | 'intro' | 'briefing' | 'playing' | 'result'

const GUIDANCE: Record<GuidanceLevel, { label: string; tone: string }> = {
  FAVORABLE: { label: 'Trajectoire favorable', tone: 'favorable' },
  A_SURVEILLER: { label: 'À surveiller', tone: 'surveiller' },
  DEFAVORABLE: { label: 'Trajectoire défavorable', tone: 'defavorable' },
}

export function FinalChallengePage() {
  const { nodeId = '' } = useParams()
  const navigate = useNavigate()
  const [phase, setPhase] = useState<Phase>('loading')
  const [attempt, setAttempt] = useState<Attempt | null>(null)
  const [selected, setSelected] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [lessons, setLessons] = useState<Lesson[] | null>(null)
  const [showLessons, setShowLessons] = useState(false)
  const [confirmQuit, setConfirmQuit] = useState(false)
  const started = useRef(false)

  // Sortie : en mode certificatif, on confirme avant de quitter une mission lancée (le score fait
  // foi) ; en formatif, sortie directe. L'apprenant reprend là où il s'est arrêté s'il revient.
  function quit() {
    if (attempt?.mode === 'CERTIFICATIF' && phase === 'playing') {
      setConfirmQuit(true)
      return
    }
    navigate(`/nodes/${nodeId}`)
  }

  function openLessons() {
    setShowLessons(true)
    if (lessons === null) {
      listNodeLessons(nodeId)
        .then(setLessons)
        .catch(() => setLessons([]))
    }
  }

  function begin() {
    setPhase('loading')
    setSelected(null)
    setAttempt(null)
    setError(null)
    // Reprise d'une tentative en cours si elle existe ; sinon on en démarre une nouvelle.
    getCurrentAttempt(nodeId)
      .then((existing) => {
        if (existing && existing.status === 'IN_PROGRESS' && existing.node) {
          setAttempt(existing)
          setPhase('playing')
          return
        }
        // Nouvelle tentative : on joue d'abord la cinématique d'entrée (SF-93) avant le briefing.
        return startChallenge(nodeId).then((a) => {
          setAttempt(a)
          setPhase('intro')
        })
      })
      .catch((e) => {
        setError(e instanceof ApiError ? e.message : 'Impossible de démarrer le Final Challenge.')
        setPhase('error')
      })
  }

  // On ne rejoue pas la reprise : on force une nouvelle tentative (bouton « Rejouer »).
  function replay() {
    setPhase('loading')
    setSelected(null)
    setAttempt(null)
    setError(null)
    startChallenge(nodeId)
      .then((a) => {
        setAttempt(a)
        setPhase('briefing')
      })
      .catch((e) => {
        setError(e instanceof ApiError ? e.message : 'Impossible de relancer le Final Challenge.')
        setPhase('error')
      })
  }

  useEffect(() => {
    if (started.current) return
    started.current = true
    begin()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [nodeId])

  async function choose() {
    if (!attempt?.node || !selected || submitting) return
    setSubmitting(true)
    setError(null)
    try {
      const next = await submitDecision(attempt.attemptId, selected)
      setAttempt(next)
      setSelected(null)
      setPhase(next.status === 'COMPLETED' ? 'result' : 'playing')
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Décision refusée.')
    } finally {
      setSubmitting(false)
    }
  }

  const tone =
    phase === 'result'
      ? attempt?.result?.passed
        ? 'favorable'
        : 'defavorable'
      : attempt?.guidance
        ? GUIDANCE[attempt.guidance].tone
        : 'neutral'

  const history = attempt?.history ?? []

  return (
    <div className={styles.stage} data-tone={tone}>
      <div className={styles.ambient} aria-hidden="true" />
      <div className={styles.frame}>
        {phase === 'loading' && <p className={styles.loading}>Préparation de la mission…</p>}

        {phase === 'error' && (
          <div className={styles.panel}>
            <p className={styles.errorText}>{error}</p>
            <Button variant="secondary" onClick={() => navigate(`/nodes/${nodeId}`)}>
              Revenir au nœud
            </Button>
          </div>
        )}

        {phase === 'intro' && attempt && (
          <ChallengeIntro
            concept={attempt.introConcept}
            title={attempt.objective ?? attempt.briefing ?? 'Final Challenge'}
            mode={attempt.mode}
            onEnter={() => setPhase('briefing')}
          />
        )}

        {phase === 'briefing' && attempt && (
          <div className={styles.panel}>
            <p className={styles.kicker}>Final Challenge</p>
            <h1 className={styles.missionTitle}>{attempt.objective ?? 'Mission'}</h1>
            <span
              className={styles.modeBadge}
              data-mode={attempt.mode === 'CERTIFICATIF' ? 'certif' : 'formatif'}
            >
              {MODE_LABEL[attempt.mode]}
            </span>
            {attempt.briefing && <p className={styles.briefing}>{attempt.briefing}</p>}
            {attempt.rules.length > 0 && (
              <div className={styles.rules}>
                <p className={styles.rulesTitle}>Règles de l'épreuve</p>
                <ul className={styles.rulesList}>
                  {attempt.rules.map((r) => (
                    <li key={r}>{r}</li>
                  ))}
                </ul>
              </div>
            )}
            <div className={styles.actions}>
              <Button onClick={() => setPhase('playing')}>Commencer la mission</Button>
              <Button variant="ghost" onClick={() => navigate(`/nodes/${nodeId}`)}>
                Plus tard
              </Button>
            </div>
          </div>
        )}

        {phase === 'playing' && attempt?.node && (
          <div className={styles.play}>
            <header className={styles.topbar}>
              <button type="button" className={styles.quit} onClick={quit}>
                ← Quitter
              </button>
              <GuidancePill guidance={attempt.guidance} />
              <div className={styles.topRight}>
                {attempt.lessonsAllowed && (
                  <button type="button" className={styles.lessonsBtn} onClick={openLessons}>
                    Consulter les cours
                  </button>
                )}
                <span className={styles.counter}>Décision {history.length + 1}</span>
              </div>
            </header>

            <section className={styles.scene} aria-live="polite">
              <h2 className={styles.sceneTitle}>{attempt.node.title}</h2>
              {attempt.node.context && <p className={styles.context}>{attempt.node.context}</p>}
              {attempt.node.event && <p className={styles.event}>{attempt.node.event}</p>}

              <ul className={styles.choices}>
                {attempt.node.choices.map((c) => {
                  const active = selected === c.id
                  return (
                    <li key={c.id}>
                      <button
                        type="button"
                        className={[styles.choice, active ? styles.choiceActive : '']
                          .filter(Boolean)
                          .join(' ')}
                        aria-pressed={active}
                        onClick={() => setSelected(c.id)}
                      >
                        <span className={styles.choiceDot} aria-hidden="true" />
                        <span>{c.label}</span>
                      </button>
                    </li>
                  )
                })}
              </ul>

              {error && <p className={styles.errorText}>{error}</p>}

              <div className={styles.actions}>
                <Button onClick={() => void choose()} disabled={!selected || submitting}>
                  {submitting ? 'Validation…' : 'Valider ma décision'}
                </Button>
              </div>
            </section>

            {history.length > 0 && <Journal history={history} />}

            {showLessons && (
              <LessonsDrawer lessons={lessons} onClose={() => setShowLessons(false)} />
            )}

            {confirmQuit && (
              <ConfirmQuit
                onCancel={() => setConfirmQuit(false)}
                onConfirm={() => navigate(`/nodes/${nodeId}`)}
              />
            )}
          </div>
        )}

        {phase === 'result' && attempt?.result && (
          <Report attempt={attempt} onReplay={replay} onBack={() => navigate(`/nodes/${nodeId}`)} />
        )}
      </div>
    </div>
  )
}

function GuidancePill({ guidance }: { guidance: GuidanceLevel | null }) {
  const meta = guidance ? GUIDANCE[guidance] : { label: 'Trajectoire en cours', tone: 'neutral' }
  return (
    <span className={styles.pill} data-tone={meta.tone}>
      <span className={styles.pillDot} aria-hidden="true" />
      {meta.label}
    </span>
  )
}

function Journal({ history }: { history: DecisionReview[] }) {
  return (
    <aside className={styles.journal} aria-label="Journal de mission">
      <h3 className={styles.journalTitle}>Journal de mission</h3>
      <ol className={styles.journalList}>
        {history.map((e) => (
          <li key={e.seq} className={styles.journalItem}>
            <span className={styles.journalNode}>{e.nodeTitle}</span>
            <span className={styles.journalChoice}>{e.choiceLabel}</span>
          </li>
        ))}
      </ol>
    </aside>
  )
}

function Report({
  attempt,
  onReplay,
  onBack,
}: {
  attempt: Attempt
  onReplay: () => void
  onBack: () => void
}) {
  const result = attempt.result!
  const verdict = result.eliminated
    ? { label: 'Mission compromise', tone: 'defavorable', note: 'Une condition éliminatoire a été déclenchée.' }
    : result.passed
      ? { label: 'Mission réussie', tone: 'favorable', note: 'Objectif atteint.' }
      : result.reinforce
        ? { label: 'À renforcer', tone: 'surveiller', note: 'Presque : quelques compétences à consolider.' }
        : { label: 'Mission échouée', tone: 'defavorable', note: 'Score insuffisant.' }

  return (
    <div className={styles.report}>
      <div className={styles.verdict} data-tone={verdict.tone}>
        <p className={styles.verdictLabel}>{verdict.label}</p>
        <p className={styles.score}>{result.globalScore}%</p>
        <p className={styles.verdictNote}>{verdict.note}</p>
      </div>

      <section className={styles.competencies}>
        <h3 className={styles.competenciesTitle}>Compétences évaluées</h3>
        {result.competencies.map((c) => (
          <div key={c.competency} className={styles.comp}>
            <div className={styles.compHead}>
              <span>{c.competency}</span>
              <span className={styles.compPct}>{c.percent}%</span>
            </div>
            <div className={styles.bar}>
              <span className={styles.barFill} style={{ width: `${c.percent}%` }} />
            </div>
          </div>
        ))}
      </section>

      {result.triggeredCritical.length > 0 && (
        <p className={styles.critical}>
          Conditions éliminatoires : {result.triggeredCritical.join(', ')}
        </p>
      )}

      {attempt.history.length > 0 && (
        <section className={styles.review}>
          <h3 className={styles.competenciesTitle}>Révision des décisions</h3>
          <ol className={styles.journalList}>
            {attempt.history.map((e) => (
              <li key={e.seq} className={styles.journalItem}>
                <span className={styles.journalNode}>{e.nodeTitle}</span>
                <span className={styles.journalChoice}>{e.choiceLabel}</span>
              </li>
            ))}
          </ol>
        </section>
      )}

      <div className={styles.actions}>
        <Button onClick={onBack}>Revenir au nœud</Button>
        {attempt.replayAllowed && (
          <Button variant="secondary" onClick={onReplay}>
            Rejouer
          </Button>
        )}
      </div>
      {!attempt.replayAllowed && (
        <p className={styles.verdictNote}>
          Rejeu non disponible : épreuve certificative (le score fait foi).
        </p>
      )}
    </div>
  )
}

function ConfirmQuit({ onCancel, onConfirm }: { onCancel: () => void; onConfirm: () => void }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onCancel()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onCancel])
  return (
    <div
      className={styles.confirmOverlay}
      role="dialog"
      aria-modal="true"
      aria-label="Quitter l'épreuve"
    >
      <button type="button" className={styles.drawerScrim} aria-label="Annuler" onClick={onCancel} />
      <div className={styles.confirmCard}>
        <h3 className={styles.confirmTitle}>Quitter l'épreuve certificative ?</h3>
        <p className={styles.confirmText}>
          Le score fait foi. Tu pourras reprendre là où tu t'es arrêté, mais le rejeu reste
          indisponible.
        </p>
        <div className={styles.actions}>
          <Button variant="secondary" onClick={onCancel}>
            Rester dans l'épreuve
          </Button>
          <Button onClick={onConfirm}>Quitter</Button>
        </div>
      </div>
    </div>
  )
}

function LessonsDrawer({ lessons, onClose }: { lessons: Lesson[] | null; onClose: () => void }) {
  return (
    <div className={styles.drawerOverlay} role="dialog" aria-label="Consultation des cours" aria-modal="true">
      <button type="button" className={styles.drawerScrim} aria-label="Fermer" onClick={onClose} />
      <aside className={styles.drawer}>
        <header className={styles.drawerHead}>
          <h3 className={styles.drawerTitle}>Cours du nœud</h3>
          <button type="button" className={styles.quit} onClick={onClose}>
            Fermer
          </button>
        </header>
        <p className={styles.drawerHint}>
          Les cours s'ouvrent dans un nouvel onglet — ta mission reste en place.
        </p>
        {lessons === null ? (
          <p className={styles.loading}>Chargement…</p>
        ) : lessons.length === 0 ? (
          <p className={styles.drawerHint}>Aucun cours rattaché à ce nœud.</p>
        ) : (
          <ol className={styles.drawerList}>
            {lessons.map((l) => (
              <li key={l.id}>
                <a
                  className={styles.drawerLink}
                  href={`/lessons/${l.id}`}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  {l.title}
                </a>
              </li>
            ))}
          </ol>
        )}
      </aside>
    </div>
  )
}
