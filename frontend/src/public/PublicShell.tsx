import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { BackButton } from '../components/BackButton'
import { ThemeToggle } from '../components/ThemeToggle'
import styles from './PublicShell.module.css'

/** Logo hexagone (identique à la landing / page d'auth). */
function HexLogo() {
  return (
    <span className={styles.logo} aria-hidden="true">
      <svg viewBox="0 0 24 24" width="26" height="26" fill="none">
        <path d="M12 2 3 7v10l9 5 9-5V7l-9-5Z" fill="var(--color-primary)" />
        <path d="M12 7 7 9.5v5L12 17l5-2.5v-5L12 7Z" fill="var(--color-on-primary)" opacity="0.9" />
      </svg>
    </span>
  )
}

/**
 * Enveloppe des pages publiques (catalogue, détail d'un parcours) : en-tête sobre et
 * pied de page, dans le thème SkillForge. « Découverte = publique, engagement = authentifié » :
 * les CTA d'engagement pointent vers l'inscription.
 */
export function PublicShell({ children }: { children: ReactNode }) {
  return (
    <div className={styles.shell}>
      <header className={styles.header}>
        <div className={styles.inner}>
          <BackButton className={styles.back} />
          <Link to="/" className={styles.brand} viewTransition>
            <HexLogo />
            SkillForge
          </Link>
          <nav className={styles.nav} aria-label="Navigation">
            <Link to="/parcours" className={styles.navLink} viewTransition>
              Parcours
            </Link>
          </nav>
          <div className={styles.actions}>
            <ThemeToggle />
            <Link to="/login" className={styles.signin} viewTransition>
              Se connecter
            </Link>
            <Link to="/login?mode=register" className={styles.cta} viewTransition>
              Commencer gratuitement
            </Link>
          </div>
        </div>
      </header>

      <main className={styles.main}>{children}</main>

      <footer className={styles.footer}>
        <div className={styles.footerInner}>
          <Link to="/" className={styles.footBrand}>
            <HexLogo />
            SkillForge
          </Link>
          <p className={styles.footText}>De débutant à professionnel, à ton rythme.</p>
          <nav className={styles.footLinks} aria-label="Liens de pied de page">
            <Link to="/parcours">Parcours</Link>
            <Link to="/login?mode=register">Créer un compte</Link>
            <Link to="/login">Se connecter</Link>
          </nav>
          <p className={styles.copy}>© 2026 SkillForge. Tous droits réservés.</p>
        </div>
      </footer>
    </div>
  )
}
