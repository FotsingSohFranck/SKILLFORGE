import { makePhotoScene } from '../PhotoScene'
import ambient from './assets/ambient.jpg'
import flux from './assets/flux.jpg'
import debit from './assets/debit.jpg'
import pipeline from './assets/pipeline.jpg'
import latence from './assets/latence.jpg'

/**
 * Cinématique « Flux de données » (SF-93c) : fibres/traînées lumineuses, étalonnée bleu.
 * Parcours : backend, backend-performance. Crédits : `assets/CREDITS.md` (Pexels).
 */
export default makePhotoScene({
  accent: '#3b82f6',
  stamp: 'Flux de données',
  ambient,
  cards: [
    { src: flux, label: 'Flux' },
    { src: pipeline, label: 'Pipeline' },
    { src: debit, label: 'Débit' },
    { src: latence, label: 'Latence' },
  ],
})
