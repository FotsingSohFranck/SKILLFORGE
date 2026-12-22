/**
 * Chargement de Google Identity Services (GIS) et typage minimal de l'API utilisée.
 * Le script est chargé une seule fois (promesse mémorisée).
 */

/** ID client OAuth Google, injecté au build (Vite). Vide ⇒ connexion Google désactivée. */
export const GOOGLE_CLIENT_ID: string = import.meta.env.VITE_GOOGLE_CLIENT_ID?.trim() ?? ''

export const googleEnabled = (): boolean => GOOGLE_CLIENT_ID.length > 0

/** Réponse de GIS passée au callback : contient l'ID token (JWT) dans `credential`. */
export interface GoogleCredentialResponse {
  credential: string
  select_by?: string
}

interface GoogleButtonOptions {
  type?: 'standard' | 'icon'
  theme?: 'outline' | 'filled_blue' | 'filled_black'
  size?: 'small' | 'medium' | 'large'
  text?: 'signin_with' | 'signup_with' | 'continue_with' | 'signin'
  shape?: 'rectangular' | 'pill' | 'circle' | 'square'
  logo_alignment?: 'left' | 'center'
  width?: number
  locale?: string
}

interface GoogleIdApi {
  initialize(config: {
    client_id: string
    callback: (response: GoogleCredentialResponse) => void
    auto_select?: boolean
    use_fedcm_for_prompt?: boolean
  }): void
  renderButton(parent: HTMLElement, options: GoogleButtonOptions): void
}

declare global {
  interface Window {
    google?: { accounts?: { id?: GoogleIdApi } }
  }
}

const GIS_SRC = 'https://accounts.google.com/gsi/client'
let loader: Promise<GoogleIdApi> | null = null

/** Charge le script GIS (une fois) et résout l'API `google.accounts.id`. */
export function loadGoogleIdentity(): Promise<GoogleIdApi> {
  if (loader) return loader
  loader = new Promise<GoogleIdApi>((resolve, reject) => {
    const existingApi = window.google?.accounts?.id
    if (existingApi) {
      resolve(existingApi)
      return
    }
    const script = document.createElement('script')
    script.src = GIS_SRC
    script.async = true
    script.defer = true
    script.onload = () => {
      const api = window.google?.accounts?.id
      if (api) resolve(api)
      else reject(new Error('Google Identity Services indisponible après chargement.'))
    }
    script.onerror = () => reject(new Error('Échec du chargement de Google Identity Services.'))
    document.head.appendChild(script)
  })
  return loader
}
