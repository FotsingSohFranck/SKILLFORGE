import { makePhotoScene } from '../PhotoScene'
import ambient from './assets/ambient.jpg'
import verrou from './assets/verrou.jpg'
import acces from './assets/acces.jpg'
import defense from './assets/defense.jpg'
import audit from './assets/audit.jpg'

/**
 * Cinématique « Sécurité » (SF-93c) : écran de code + cadenas, étalonnée ambre.
 * Parcours : api-security. Crédits : `assets/CREDITS.md` (Pexels).
 */
export default makePhotoScene({
  accent: '#f5a623',
  stamp: 'Sécurité',
  ambient,
  cards: [
    { src: verrou, label: 'Verrou' },
    { src: acces, label: 'Accès' },
    { src: defense, label: 'Défense' },
    { src: audit, label: 'Audit' },
  ],
})
