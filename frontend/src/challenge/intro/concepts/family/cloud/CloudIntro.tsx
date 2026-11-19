import { makePhotoScene } from '../PhotoScene'
import ambient from './assets/ambient.jpg'
import region from './assets/region.jpg'
import echelle from './assets/echelle.jpg'
import ressources from './assets/ressources.jpg'
import reseau from './assets/reseau.jpg'

/**
 * Cinématique « Infrastructure » (SF-93c) : ciel/nuages + infra, étalonnée violet.
 * Parcours : terraform, aws. Crédits : `assets/CREDITS.md` (Pexels).
 */
export default makePhotoScene({
  accent: '#7c5cff',
  stamp: 'Infrastructure',
  ambient,
  cards: [
    { src: region, label: 'Région' },
    { src: ressources, label: 'Ressources' },
    { src: reseau, label: 'Réseau' },
    { src: echelle, label: 'Échelle' },
  ],
})
