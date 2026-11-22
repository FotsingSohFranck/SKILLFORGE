import { useEffect, useRef, useState } from 'react'
import { deleteNote, getNoteByTarget, upsertNote, type NoteTarget } from '../api/notes'
import styles from './NoteEditor.module.css'

type SaveState = 'idle' | 'saving' | 'saved' | 'error'

interface Props {
  targetType: NoteTarget
  /** Id du nœud ou de la leçon noté. */
  targetId: string
  roadmapId: string
  nodeId: string
  title?: string
}

const legacyKey = (lessonId: string) => `lesson-note-${lessonId}`

/**
 * Bloc-notes personnel (SF-96) persisté côté serveur avec autosave (debounce).
 * Reprise douce des anciennes notes localStorage (par leçon) à la première ouverture.
 */
export function NoteEditor({ targetType, targetId, roadmapId, nodeId, title = 'Mes notes' }: Props) {
  const [value, setValue] = useState('')
  const [state, setState] = useState<SaveState>('idle')
  const [ready, setReady] = useState(false)
  const lastSaved = useRef('')
  const timer = useRef<number | null>(null)

  // Chargement initial + migration one-shot depuis localStorage (anciennes notes de leçon).
  useEffect(() => {
    let active = true
    setReady(false)
    setState('idle')
    getNoteByTarget(targetType, targetId)
      .then((note) => {
        if (!active) return
        let initial = note?.body ?? ''
        if (!initial && targetType === 'LESSON') {
          let legacy = ''
          try {
            legacy = localStorage.getItem(legacyKey(targetId)) ?? ''
          } catch {
            legacy = ''
          }
          if (legacy.trim()) {
            initial = legacy
            upsertNote({ targetType, targetId, roadmapId, nodeId, body: legacy })
              .then(() => {
                try {
                  localStorage.removeItem(legacyKey(targetId))
                } catch {
                  // sans conséquence
                }
              })
              .catch(() => {})
          }
        }
        lastSaved.current = initial
        setValue(initial)
        setReady(true)
      })
      .catch(() => {
        if (!active) return
        setValue('')
        setReady(true)
      })
    return () => {
      active = false
      if (timer.current) window.clearTimeout(timer.current)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [targetType, targetId])

  function persist(next: string) {
    const prev = lastSaved.current
    if (next === prev) {
      setState('saved')
      return
    }
    setState('saving')
    const done = () => {
      lastSaved.current = next
      setState('saved')
    }
    const fail = () => setState('error')
    if (next.trim()) {
      upsertNote({ targetType, targetId, roadmapId, nodeId, body: next }).then(done).catch(fail)
    } else if (prev.trim()) {
      deleteNote(targetType, targetId).then(done).catch(fail)
    } else {
      done()
    }
  }

  function onChange(next: string) {
    setValue(next)
    setState('idle')
    if (timer.current) window.clearTimeout(timer.current)
    timer.current = window.setTimeout(() => persist(next), 600)
  }

  const statusLabel =
    state === 'saving'
      ? 'Enregistrement…'
      : state === 'saved'
        ? 'Enregistré'
        : state === 'error'
          ? "Échec de l'enregistrement"
          : value
            ? 'Modification…'
            : ''

  return (
    <details className={styles.wrap}>
      <summary className={styles.summary}>
        {title}
        {value.trim() && <span className={styles.badge}>•</span>}
      </summary>
      <div className={styles.body}>
        <textarea
          className={styles.textarea}
          placeholder="Écris tes notes… (enregistrées sur ton compte, synchronisées)"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          rows={6}
          disabled={!ready}
        />
        <div className={styles.status} data-state={state}>
          {statusLabel}
        </div>
      </div>
    </details>
  )
}
