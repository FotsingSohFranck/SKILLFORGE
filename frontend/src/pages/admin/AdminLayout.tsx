import { NavLink, Outlet } from 'react-router-dom'
import styles from './AdminLayout.module.css'

/** Sections de la console d'administration (SF-97). Les non livrées affichent « à venir ». */
const SECTIONS: { to: string; label: string; end?: boolean }[] = [
  { to: '/admin', label: 'Tableau de bord', end: true },
  { to: '/admin/utilisateurs', label: 'Utilisateurs' },
  { to: '/admin/contenu', label: 'Contenu' },
  { to: '/admin/evaluations', label: 'Évaluations' },
  { to: '/admin/analytics', label: 'Analytics' },
  { to: '/admin/audit', label: 'Audit' },
  { to: '/admin/moderation', label: 'Modération' },
  { to: '/admin/images', label: 'Images' },
  { to: '/admin/parametres', label: 'Paramètres' },
]

function tabClass({ isActive }: { isActive: boolean }): string {
  return [styles.tab, 'sf-pressable', isActive ? styles.active : ''].filter(Boolean).join(' ')
}

/**
 * Shell de la zone d'administration (SF-97a). Fournit l'en-tête, la navigation entre sections
 * et le point de montage des sous-pages. L'accès est déjà restreint au rôle ADMIN par la route
 * parente (`RequireRole`).
 */
export function AdminLayout() {
  return (
    <div className={styles.page}>
      {/* En-tête + onglets collants (sous le header global) : seul le contenu défile dessous. */}
      <div className={styles.topbar}>
        <header className={styles.head}>
          <h1 className={styles.title}>Administration</h1>
          <p className={styles.subtitle}>
            Console réservée aux administrateurs : utilisateurs, contenu, évaluations et supervision.
          </p>
        </header>

        <nav className={styles.tabs} aria-label="Sections d'administration">
          {SECTIONS.map((s) => (
            <NavLink key={s.to} to={s.to} end={s.end} className={tabClass}>
              {s.label}
            </NavLink>
          ))}
        </nav>
      </div>

      <div className={styles.body}>
        <Outlet />
      </div>
    </div>
  )
}
