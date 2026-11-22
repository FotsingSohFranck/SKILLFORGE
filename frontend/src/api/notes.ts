import { apiFetch } from './client'

/** Carnet de notes personnel (SF-96) — client HTTP typé. Le serveur fait foi. */

export type NoteTarget = 'NODE' | 'LESSON'

export interface Note {
  targetType: NoteTarget
  /** Id du nœud ou de la leçon selon targetType. */
  targetId: string
  roadmapId: string
  nodeId: string
  body: string
  updatedAt: string
}

export interface UpsertNoteInput {
  targetType: NoteTarget
  targetId: string
  roadmapId: string
  nodeId: string
  body: string
}

/** Toutes mes notes (le front les regroupe par parcours → nœud). */
export function listNotes(): Promise<Note[]> {
  return apiFetch<Note[]>('GET', '/notes')
}

/** Ma note sur une cible donnée, ou null si aucune. */
export function getNoteByTarget(targetType: NoteTarget, targetId: string): Promise<Note | null> {
  return apiFetch<Note | null>(
    'GET',
    `/notes/by-target?targetType=${targetType}&targetId=${encodeURIComponent(targetId)}`,
  )
}

/** Crée ou met à jour ma note sur la cible. */
export function upsertNote(input: UpsertNoteInput): Promise<Note> {
  return apiFetch<Note>('PUT', '/notes', input)
}

/** Supprime ma note sur la cible ; renvoie true si une note a été retirée. */
export function deleteNote(targetType: NoteTarget, targetId: string): Promise<boolean> {
  return apiFetch<boolean>(
    'DELETE',
    `/notes?targetType=${targetType}&targetId=${encodeURIComponent(targetId)}`,
  )
}
