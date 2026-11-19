import { makePhotoScene } from '../PhotoScene'
import ambient from './assets/ambient.jpg'
import modele from './assets/modele.jpg'
import prompt from './assets/prompt.jpg'
import tokens from './assets/tokens.jpg'
import inference from './assets/inference.jpg'

/**
 * Cinématique « Inférence » (SF-93c) : fibres/particules lumineuses, étalonnée violet.
 * Parcours : prompt-engineering. Crédits : `assets/CREDITS.md` (Pexels).
 */
export default makePhotoScene({
  accent: '#8b5cf6',
  stamp: 'Inférence',
  ambient,
  cards: [
    { src: modele, label: 'Modèle' },
    { src: prompt, label: 'Prompt' },
    { src: tokens, label: 'Tokens' },
    { src: inference, label: 'Inférence' },
  ],
})
