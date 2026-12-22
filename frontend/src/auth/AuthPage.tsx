import { useCallback, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { ApiError } from '../api/types'
import { BackButton } from '../components/BackButton'
import { Button } from '../components/Button'
import { Callout } from '../components/Callout'
import { Card } from '../components/Card'
import { ThemeToggle } from '../components/ThemeToggle'
import { useAuth } from './authStore'
import { GoogleSignInButton } from './GoogleSignInButton'
import { LoginForm } from './LoginForm'
import { RegisterForm } from './RegisterForm'
import styles from './AuthPage.module.css'

/** Page publique d'authentification : panneau formulaire + panneau image (hero). */
export function AuthPage() {
  const [params] = useSearchParams()
  // Les CTA « Commencer gratuitement » de la vitrine ouvrent directement l'inscription.
  const [mode, setMode] = useState<'login' | 'register'>(
    params.get('mode') === 'register' ? 'register' : 'login',
  )
  const loginWithGoogle = useAuth((s) => s.loginWithGoogle)
  const [googleError, setGoogleError] = useState<string | null>(null)

  // Connexion Google : échange l'ID token contre une session (le routeur redirige ensuite
  // automatiquement quand le statut passe à « authenticated »).
  const handleGoogle = useCallback(
    async (idToken: string) => {
      setGoogleError(null)
      try {
        await loginWithGoogle(idToken)
      } catch (err) {
        setGoogleError(err instanceof ApiError ? err.message : 'Connexion Google impossible.')
      }
    },
    [loginWithGoogle],
  )

  return (
    <div className={styles.page}>
      <div className={styles.formPanel}>
        <div className={styles.topbar}>
          <BackButton />
          <ThemeToggle />
        </div>
        <div className={`${styles.center} sf-stagger`}>
          <div className={styles.brand}>
            <span className={styles.logo} aria-hidden="true">
              <svg viewBox="0 0 24 24" width="42" height="42" fill="none">
                <path d="M12 2 3 7v10l9 5 9-5V7l-9-5Z" fill="var(--color-primary)" />
                <path d="M12 7 7 9.5v5L12 17l5-2.5v-5L12 7Z" fill="var(--color-on-primary)" opacity="0.9" />
              </svg>
            </span>
            <h1 className={styles.title}>SkillForge</h1>
            <p className={styles.tagline}>De débutant à professionnel, à ton rythme.</p>
          </div>

          <Card title={mode === 'login' ? 'Connexion' : 'Créer un compte'} className={styles.card}>
            {mode === 'login' ? <LoginForm /> : <RegisterForm />}

            <div className={styles.divider}>
              <span>ou</span>
            </div>
            {googleError && (
              <Callout tone="danger" role="alert">
                {googleError}
              </Callout>
            )}
            <GoogleSignInButton onCredential={handleGoogle} onError={setGoogleError} />

            {mode === 'login' && (
              <div className={styles.forgot}>
                <Link to="/forgot-password" className={styles.link}>
                  Mot de passe oublié ?
                </Link>
              </div>
            )}

            <div className={styles.divider}>
              <span>{mode === 'login' ? 'Nouveau sur SkillForge ?' : 'Déjà inscrit ?'}</span>
            </div>
            <Button
              type="button"
              variant="ghost"
              className={styles.switchBtn}
              onClick={() => setMode(mode === 'login' ? 'register' : 'login')}
            >
              {mode === 'login' ? 'Créer un compte' : 'Se connecter'}
            </Button>
          </Card>
        </div>
      </div>

      <aside className={styles.imagePanel} aria-hidden="true">
        <img className={styles.imagePanelImg} src="/images/hero-home.jpg" alt="" />
        <div className={styles.imagePanelScrim} />
        <p className={styles.imagePanelQuote}>
          Apprends le backend pas à pas, du premier concept jusqu'au niveau pro.
        </p>
      </aside>
    </div>
  )
}
