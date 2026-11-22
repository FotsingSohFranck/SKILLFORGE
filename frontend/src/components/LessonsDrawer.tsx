import { useEffect, useState } from 'react'
import { getLesson } from '../api/catalogue'
import { type Lesson, type LessonDetail } from '../api/types'
import { LessonSections } from './LessonSections'
import styles from './LessonsDrawer.module.css'

/**
 * Panneau « Consulter les cours » : liste les cours du nœud et permet de les lire **dans la page**,
 * sans redirection ni nouvel onglet — l'épreuve en cours (serveur = source de vérité) reste intacte.
 * Partagé par le Final Challenge et l'Épreuve de maîtrise.
 */
export function LessonsDrawer({ lessons, onClose }: { lessons: Lesson[] | null; onClose: () => void }) {
  const [reading, setReading] = useState<Lesson | null>(null)
  const [detail, setDetail] = useState<LessonDetail | null>(null)
  const [loadingLesson, setLoadingLesson] = useState(false)
  const [lessonError, setLessonError] = useState(false)

  function openLesson(lesson: Lesson) {
    setReading(lesson)
    setDetail(null)
    setLessonError(false)
    setLoadingLesson(true)
    getLesson(lesson.id)
      .then((d) => setDetail(d))
      .catch(() => setLessonError(true))
      .finally(() => setLoadingLesson(false))
  }
  function backToList() {
    setReading(null)
    setDetail(null)
    setLessonError(false)
  }

  // Échap : revenir à la liste si on lit un cours, sinon fermer le panneau.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== 'Escape') return
      if (reading) backToList()
      else onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [reading, onClose])

  return (
    <div className={styles.drawerOverlay} role="dialog" aria-label="Consultation des cours" aria-modal="true">
      <button type="button" className={styles.drawerScrim} aria-label="Fermer" onClick={onClose} />
      <aside className={styles.drawer} data-reading={reading ? 'true' : 'false'}>
        <header className={styles.drawerHead}>
          {reading ? (
            <button type="button" className={styles.quit} onClick={backToList}>
              ← Tous les cours
            </button>
          ) : (
            <h3 className={styles.drawerTitle}>Cours du nœud</h3>
          )}
          <button type="button" className={styles.quit} onClick={onClose}>
            Fermer
          </button>
        </header>

        {reading ? (
          <div className={styles.reader}>
            <h3 className={styles.readerTitle}>{reading.title}</h3>
            {loadingLesson && <p className={styles.loading}>Chargement…</p>}
            {lessonError && <p className={styles.errorText}>Cours indisponible pour le moment.</p>}
            {detail && <LessonSections sections={detail.sections} />}
          </div>
        ) : (
          <>
            <p className={styles.drawerHint}>Lis un cours sans quitter ton épreuve.</p>
            {lessons === null ? (
              <p className={styles.loading}>Chargement…</p>
            ) : lessons.length === 0 ? (
              <p className={styles.drawerHint}>Aucun cours rattaché à ce nœud.</p>
            ) : (
              <ol className={styles.drawerList}>
                {lessons.map((l) => (
                  <li key={l.id}>
                    <button type="button" className={styles.drawerLink} onClick={() => openLesson(l)}>
                      {l.title}
                    </button>
                  </li>
                ))}
              </ol>
            )}
          </>
        )}
      </aside>
    </div>
  )
}
