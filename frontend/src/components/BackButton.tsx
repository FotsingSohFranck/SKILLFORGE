import { useNavigate } from 'react-router-dom'
import styles from './BackButton.module.css'

interface BackButtonProps {
  /** Destination si aucune page précédente n'existe (onglet neuf, lien direct). */
  fallback?: string
  label?: string
  className?: string
}

/**
 * Bouton « Retour » cohérent sur toutes les pages publiques.
 * Revient à la page précédente de l'app si elle existe (navigate(-1)),
 * sinon retombe proprement sur `fallback` avec le fondu de navigation.
 */
export function BackButton({ fallback = '/', label = 'Retour', className }: BackButtonProps) {
  const navigate = useNavigate()
  const goBack = () => {
    const idx = typeof window.history.state?.idx === 'number' ? window.history.state.idx : 0
    if (idx > 0) navigate(-1)
    else navigate(fallback, { viewTransition: true })
  }
  return (
    <button
      type="button"
      className={className ? `${styles.backBtn} ${className}` : styles.backBtn}
      onClick={goBack}
    >
      <svg viewBox="0 0 24 24" width="18" height="18" fill="none" aria-hidden="true">
        <path
          d="M15 18l-6-6 6-6"
          stroke="currentColor"
          strokeWidth="2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
      {label}
    </button>
  )
}
