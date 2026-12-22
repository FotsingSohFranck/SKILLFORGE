import { create } from 'zustand'

/**
 * Clés d'images remplacées en admin (Lot C). Chargées une fois au démarrage via l'endpoint
 * public `GET /api/v1/media`. Le résolveur `ResponsiveImage` lit cet ensemble pour servir
 * l'image serveur (`/api/v1/media/...`) quand une clé est remplacée, sinon l'image figée.
 */
interface MediaOverridesState {
  keys: Set<string>
  loaded: boolean
  load: () => Promise<void>
}

export const useMediaOverrides = create<MediaOverridesState>((set) => ({
  keys: new Set(),
  loaded: false,
  load: async () => {
    try {
      const res = await fetch('/api/v1/media')
      const json = (await res.json()) as { data?: string[] }
      set({ keys: new Set(json?.data ?? []), loaded: true })
    } catch {
      set({ loaded: true })
    }
  },
}))

/** Clé média (chemin sous /images sans extension) depuis un src figé, ou null si non applicable. */
export function mediaKeyFromSrc(src: string): string | null {
  const m = src.match(/^\/?images\/(.+)\.(?:jpe?g|png|webp)$/i)
  return m ? m[1] : null
}
