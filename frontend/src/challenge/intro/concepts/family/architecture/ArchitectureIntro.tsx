import { makePhotoScene } from '../PhotoScene'
import ambient from './assets/ambient.jpg'
import plan from './assets/plan.jpg'
import composants from './assets/composants.jpg'
import mesure from './assets/mesure.jpg'
import structure from './assets/structure.jpg'

/**
 * Cinématique « Architecture » (SF-93c) : plans/blueprints, étalonnée bleu.
 * Parcours : software-design, software-architect. Crédits : `assets/CREDITS.md` (Pexels).
 */
export default makePhotoScene({
  accent: '#2d6cdf',
  stamp: 'Architecture',
  ambient,
  cards: [
    { src: plan, label: 'Plan' },
    { src: composants, label: 'Composants' },
    { src: structure, label: 'Structure' },
    { src: mesure, label: 'Mesure' },
  ],
})
