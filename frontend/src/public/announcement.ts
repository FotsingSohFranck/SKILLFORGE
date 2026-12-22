import { rawRequest } from '../api/client'
import type { Announcement } from '../api/types'

/** Lecture publique (sans authentification) de la bannière d'annonce, pour la landing. */
export function fetchPublicAnnouncement(): Promise<Announcement> {
  return rawRequest<Announcement>('GET', '/announcement')
}
