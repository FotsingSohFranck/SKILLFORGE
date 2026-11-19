import { makePhotoScene } from '../PhotoScene'
import ambient from './assets/ambient.jpg'
import rack from './assets/rack.jpg'
import cables from './assets/cables.jpg'
import bluesrv from './assets/bluesrv.jpg'
import aisle from './assets/aisle.jpg'

/**
 * Cinématique « Orchestration » (SF-93c) : vraies photos de datacenter/serveurs/réseau,
 * étalonnées cyan. Parcours : kubernetes, kcna, cka, ckad, docker, dapr.
 * Crédits images : `assets/CREDITS.md` (Pexels, licence libre).
 */
export default makePhotoScene({
  accent: '#22b8cf',
  stamp: 'Orchestration',
  ambient,
  cards: [
    { src: rack, label: 'Nœud' },
    { src: bluesrv, label: 'Cluster' },
    { src: cables, label: 'Réseau' },
    { src: aisle, label: 'Baies' },
  ],
})
