import { useEffect, useRef, useState } from 'react'
import { useTheme } from '../theme/themeStore'
import {
  GOOGLE_CLIENT_ID,
  googleEnabled,
  loadGoogleIdentity,
  type GoogleCredentialResponse,
} from './googleClient'
import styles from './GoogleButton.module.css'

interface Props {
  /** Appelé avec l'ID token Google (JWT) à valider côté backend. */
  onCredential: (idToken: string) => void
  /** Signalement d'une erreur (chargement GIS ou fonction non configurée). */
  onError?: (message: string) => void
}

/** Logo « G » officiel Google (4 couleurs), pour le bouton maison. */
function GoogleLogo() {
  return (
    <svg className={styles.icon} viewBox="0 0 48 48" aria-hidden="true">
      <path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z" />
      <path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z" />
      <path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z" />
      <path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z" />
    </svg>
  )
}

/**
 * Bouton « Continuer avec Google ».
 * - Si un ID client est configuré au build : rend le bouton officiel Google Identity Services
 *   (connexion réelle ; au clic Google renvoie un ID token via {@link Props.onCredential}).
 * - Sinon : rend un bouton maison (toujours visible) qui, au clic, indique que la connexion
 *   Google n'est pas encore configurée. Ainsi le bouton apparaît sur les pages connexion/inscription.
 */
export function GoogleSignInButton({ onCredential, onError }: Props) {
  const theme = useTheme((s) => s.theme)
  const containerRef = useRef<HTMLDivElement | null>(null)
  const [failed, setFailed] = useState(false)
  const enabled = googleEnabled()

  useEffect(() => {
    if (!enabled) return
    let cancelled = false

    loadGoogleIdentity()
      .then((api) => {
        if (cancelled || !containerRef.current) return
        api.initialize({
          client_id: GOOGLE_CLIENT_ID,
          callback: (response: GoogleCredentialResponse) => {
            if (response.credential) onCredential(response.credential)
          },
          use_fedcm_for_prompt: true,
        })
        containerRef.current.innerHTML = ''
        api.renderButton(containerRef.current, {
          type: 'standard',
          theme: theme === 'dark' ? 'outline' : 'filled_black',
          size: 'large',
          text: 'continue_with',
          shape: 'rectangular',
          logo_alignment: 'center',
          width: 320,
          locale: 'fr',
        })
      })
      .catch((err: unknown) => {
        if (cancelled) return
        setFailed(true)
        onError?.(err instanceof Error ? err.message : 'Google indisponible.')
      })

    return () => {
      cancelled = true
    }
  }, [enabled, theme, onCredential, onError])

  // Bouton officiel Google (connexion réelle) quand c'est configuré et chargé.
  if (enabled && !failed) {
    return <div ref={containerRef} style={{ display: 'flex', justifyContent: 'center' }} />
  }

  // Bouton maison visible : placeholder (non configuré) ou repli si GIS a échoué.
  return (
    <button
      type="button"
      className={styles.btn}
      onClick={() =>
        onError?.(
          'Connexion Google pas encore configurée : renseigne SF_GOOGLE_CLIENT_ID dans .env, puis reconstruis.',
        )
      }
    >
      <GoogleLogo />
      Continuer avec Google
    </button>
  )
}
