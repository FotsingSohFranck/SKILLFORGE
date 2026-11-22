import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { getNode, listNodeLessons, listRoadmaps } from '../api/catalogue'
import { deleteNote, listNotes, type Note } from '../api/notes'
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

function excerpt(body: string): string {
  const flat = body.replace(/\s+/g, ' ').trim()
  return flat.length > 220 ? `${flat.slice(0, 220)}…` : flat
}

function unique(values: string[]): string[] {
  return Array.from(new Set(values))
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

  async function remove(note: Note) {
    try {
      await deleteNote(note.targetType, note.targetId)
      setNotes((prev) =>
        prev.filter((n) => !(n.targetType === note.targetType && n.targetId === note.targetId)),
      )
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
          Toutes tes notes, classées par parcours puis par nœud. Clique pour revenir à la leçon ou au
          nœud et les modifier.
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
                <div className={styles.note}>
                  <div className={styles.noteHead}>
                    <span className={styles.chip}>Note du nœud</span>
                    <div className={styles.noteActions}>
                      <Link to={`/nodes/${node.nodeId}`} className={styles.action}>
                        Modifier
                      </Link>
                      <button
                        type="button"
                        className={styles.actionDanger}
                        onClick={() => remove(node.nodeNote!)}
                      >
                        Supprimer
                      </button>
                    </div>
                  </div>
                  <p className={styles.excerpt}>{excerpt(node.nodeNote.body)}</p>
                </div>
              )}

              {node.lessonNotes.map(({ note, lessonTitle }) => (
                <div key={note.targetId} className={styles.note}>
                  <div className={styles.noteHead}>
                    <Link to={`/lessons/${note.targetId}`} className={styles.chipLink}>
                      {lessonTitle}
                    </Link>
                    <div className={styles.noteActions}>
                      <Link to={`/lessons/${note.targetId}`} className={styles.action}>
                        Modifier
                      </Link>
                      <button
                        type="button"
                        className={styles.actionDanger}
                        onClick={() => remove(note)}
                      >
                        Supprimer
                      </button>
                    </div>
                  </div>
                  <p className={styles.excerpt}>{excerpt(note.body)}</p>
                </div>
              ))}
            </article>
          ))}
        </section>
      ))}
    </div>
  )
}
