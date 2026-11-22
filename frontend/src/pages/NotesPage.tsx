import { useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { getNode, listNodeLessons, listRoadmaps } from '../api/catalogue'
import { deleteNote, listNotes, upsertNote, type Note } from '../api/notes'
import { useToasts } from '../components/toast/toastStore'
import styles from './NotesPage.module.css'

interface LessonNoteView {
  note: Note
  lessonTitle: string
}
interface NodeGroup {
  nodeId: string
  nodeTitle: string
  nodeNote: Note | null
  lessonNotes: LessonNoteView[]
}
interface RoadmapGroup {
  roadmapId: string
  roadmapTitle: string
  nodes: NodeGroup[]
}

type SaveState = 'idle' | 'saving' | 'saved' | 'error'

function excerpt(body: string): string {
  const flat = body.replace(/\s+/g, ' ').trim()
  return flat.length > 220 ? `${flat.slice(0, 220)}…` : flat
}

function unique(values: string[]): string[] {
  return Array.from(new Set(values))
}

/** Carte d'une note : lecture (extrait) + édition sur place (textarea + autosave serveur). */
function NoteCard({
  note,
  label,
  onDelete,
  onGone,
  onBody,
}: {
  note: Note
  /** Chip « Note du nœud » ou lien vers la leçon. */
  label: ReactNode
  /** Suppression explicite (bouton) : supprime côté serveur puis retire. */
  onDelete: () => void
  /** La note a été vidée (donc déjà supprimée côté serveur) : retirer de la liste. */
  onGone: () => void
  /** Corps mis à jour (rafraîchit l'extrait). */
  onBody: (body: string) => void
}) {
  const [editing, setEditing] = useState(false)
  const [draft, setDraft] = useState(note.body)
  const [state, setState] = useState<SaveState>('idle')
  const timer = useRef<number | null>(null)
  const areaRef = useRef<HTMLTextAreaElement>(null)

  useEffect(() => {
    if (editing) areaRef.current?.focus()
  }, [editing])

  useEffect(() => {
    return () => {
      if (timer.current) window.clearTimeout(timer.current)
    }
  }, [])

  function persist(next: string) {
    if (!next.trim()) {
      setState('saving')
      deleteNote(note.targetType, note.targetId)
        .then(() => onGone())
        .catch(() => setState('error'))
      return
    }
    setState('saving')
    upsertNote({
      targetType: note.targetType,
      targetId: note.targetId,
      roadmapId: note.roadmapId,
      nodeId: note.nodeId,
      body: next,
    })
      .then(() => {
        setState('saved')
        onBody(next)
      })
      .catch(() => setState('error'))
  }

  function onChange(next: string) {
    setDraft(next)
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
          : ''

  return (
    <div className={styles.note}>
      <div className={styles.noteHead}>
        {label}
        <div className={styles.noteActions}>
          <button
            type="button"
            className={styles.action}
            onClick={() => {
              setDraft(note.body)
              setState('idle')
              setEditing((e) => !e)
            }}
          >
            {editing ? 'Fermer' : 'Modifier'}
          </button>
          <button type="button" className={styles.actionDanger} onClick={onDelete}>
            Supprimer
          </button>
        </div>
      </div>
      {editing ? (
        <>
          <textarea
            ref={areaRef}
            className={styles.editArea}
            value={draft}
            rows={5}
            onChange={(e) => onChange(e.target.value)}
          />
          <div className={styles.status} data-state={state}>
            {statusLabel}
          </div>
        </>
      ) : (
        <p className={styles.excerpt}>{excerpt(note.body)}</p>
      )}
    </div>
  )
}

/** Index « Mes notes » : toutes les notes de l'apprenant, classées par parcours → nœud. */
export function NotesPage() {
  const [notes, setNotes] = useState<Note[]>([])
  const [roadmapTitles, setRoadmapTitles] = useState<Record<string, string>>({})
  const [nodeTitles, setNodeTitles] = useState<Record<string, string>>({})
  const [lessonTitles, setLessonTitles] = useState<Record<string, string>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const toasts = useToasts()

  useEffect(() => {
    let active = true
    setLoading(true)
    setError(false)
    ;(async () => {
      try {
        const all = await listNotes()
        if (!active) return
        setNotes(all)
        if (all.length === 0) {
          setLoading(false)
          return
        }
        const roadmaps = await listRoadmaps()
        const rMap: Record<string, string> = {}
        for (const r of roadmaps) rMap[r.id] = r.title

        const nodeIds = unique(all.map((n) => n.nodeId))
        const nodes = await Promise.all(nodeIds.map((id) => getNode(id).catch(() => null)))
        const nMap: Record<string, string> = {}
        nodes.forEach((node, i) => {
          nMap[nodeIds[i]] = node?.title ?? 'Nœud'
        })

        const lessonNodeIds = unique(
          all.filter((n) => n.targetType === 'LESSON').map((n) => n.nodeId),
        )
        const lessonLists = await Promise.all(
          lessonNodeIds.map((id) => listNodeLessons(id).catch(() => [])),
        )
        const lMap: Record<string, string> = {}
        for (const list of lessonLists) for (const lesson of list) lMap[lesson.id] = lesson.title

        if (!active) return
        setRoadmapTitles(rMap)
        setNodeTitles(nMap)
        setLessonTitles(lMap)
        setLoading(false)
      } catch {
        if (active) {
          setError(true)
          setLoading(false)
        }
      }
    })()
    return () => {
      active = false
    }
  }, [])

  const groups = useMemo<RoadmapGroup[]>(() => {
    const byRoadmap = new Map<string, Map<string, NodeGroup>>()
    for (const note of notes) {
      let nodes = byRoadmap.get(note.roadmapId)
      if (!nodes) {
        nodes = new Map()
        byRoadmap.set(note.roadmapId, nodes)
      }
      let group = nodes.get(note.nodeId)
      if (!group) {
        group = {
          nodeId: note.nodeId,
          nodeTitle: nodeTitles[note.nodeId] ?? 'Nœud',
          nodeNote: null,
          lessonNotes: [],
        }
        nodes.set(note.nodeId, group)
      }
      if (note.targetType === 'NODE') {
        group.nodeNote = note
      } else {
        group.lessonNotes.push({ note, lessonTitle: lessonTitles[note.targetId] ?? 'Leçon' })
      }
    }
    return Array.from(byRoadmap.entries())
      .map(([roadmapId, nodes]) => ({
        roadmapId,
        roadmapTitle: roadmapTitles[roadmapId] ?? 'Parcours',
        nodes: Array.from(nodes.values()).sort((a, b) => a.nodeTitle.localeCompare(b.nodeTitle)),
      }))
      .sort((a, b) => a.roadmapTitle.localeCompare(b.roadmapTitle))
  }, [notes, roadmapTitles, nodeTitles, lessonTitles])

  function dropFromState(note: Note) {
    setNotes((prev) =>
      prev.filter((n) => !(n.targetType === note.targetType && n.targetId === note.targetId)),
    )
  }

  function setBody(note: Note, body: string) {
    setNotes((prev) =>
      prev.map((n) =>
        n.targetType === note.targetType && n.targetId === note.targetId ? { ...n, body } : n,
      ),
    )
  }

  async function remove(note: Note) {
    try {
      await deleteNote(note.targetType, note.targetId)
      dropFromState(note)
      toasts.push('success', 'Note supprimée.')
    } catch {
      toasts.push('danger', 'Suppression impossible.')
    }
  }

  return (
    <div className={styles.page}>
      <header className={styles.head}>
        <h1 className={styles.title}>Mes notes</h1>
        <p className={styles.subtitle}>
          Toutes tes notes, classées par parcours puis par nœud. « Modifier » ouvre la note ici même ;
          le titre renvoie à la leçon ou au nœud.
        </p>
      </header>

      {loading && <p className={styles.muted}>Chargement…</p>}
      {error && <p className={styles.error}>Impossible de charger tes notes.</p>}
      {!loading && !error && notes.length === 0 && (
        <p className={styles.muted}>
          Tu n'as pas encore de note. Ouvre une leçon ou un nœud et déplie « Mes notes » pour en
          écrire une.
        </p>
      )}

      {groups.map((roadmap) => (
        <section key={roadmap.roadmapId} className={styles.roadmap}>
          <h2 className={styles.roadmapTitle}>{roadmap.roadmapTitle}</h2>
          {roadmap.nodes.map((node) => (
            <article key={node.nodeId} className={styles.node}>
              <Link to={`/nodes/${node.nodeId}`} className={styles.nodeTitle}>
                {node.nodeTitle}
              </Link>

              {node.nodeNote && (
                <NoteCard
                  note={node.nodeNote}
                  label={<span className={styles.chip}>Note du nœud</span>}
                  onDelete={() => remove(node.nodeNote!)}
                  onGone={() => dropFromState(node.nodeNote!)}
                  onBody={(body) => setBody(node.nodeNote!, body)}
                />
              )}

              {node.lessonNotes.map(({ note, lessonTitle }) => (
                <NoteCard
                  key={note.targetId}
                  note={note}
                  label={
                    <Link to={`/lessons/${note.targetId}`} className={styles.chipLink}>
                      {lessonTitle}
                    </Link>
                  }
                  onDelete={() => remove(note)}
                  onGone={() => dropFromState(note)}
                  onBody={(body) => setBody(note, body)}
                />
              ))}
            </article>
          ))}
        </section>
      ))}
    </div>
  )
}
