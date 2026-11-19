import { makePhotoScene } from '../PhotoScene'
import ambient from './assets/ambient.jpg'
import code from './assets/code.jpg'
import types from './assets/types.jpg'
import build from './assets/build.jpg'
import exec from './assets/exec.jpg'

/**
 * Cinématique « Compilation » (SF-93c) : écrans de code colorés, étalonnée magenta.
 * Parcours : rust, java-17-21. Crédits : `assets/CREDITS.md` (Pexels).
 */
export default makePhotoScene({
  accent: '#a855f7',
  stamp: 'Compilation',
  ambient,
  cards: [
    { src: code, label: 'Code' },
    { src: types, label: 'Types' },
    { src: build, label: 'Build' },
    { src: exec, label: 'Exécution' },
  ],
})
