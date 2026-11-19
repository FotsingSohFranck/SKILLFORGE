import type { ReactNode } from 'react'

/**
 * Jeu d'icônes « trait » (stroke) partagé par les cinématiques de famille (SF-93c).
 * Chaque glyphe est un contenu SVG 24×24, dessiné en `currentColor` — donc coloré par
 * l'accent de la famille via la CSS. Volontairement simple et sans remplissage pour
 * rester lisible en clair comme en sombre et peser quasi rien.
 */
export type GlyphName =
  | 'cube'
  | 'pod'
  | 'helm'
  | 'nodes'
  | 'gauge'
  | 'cloud'
  | 'server'
  | 'terminal'
  | 'layers'
  | 'database'
  | 'flow'
  | 'bolt'
  | 'shield'
  | 'lock'
  | 'key'
  | 'scan'
  | 'braces'
  | 'cpu'
  | 'branch'
  | 'package'
  | 'ruler'
  | 'graph'
  | 'spark'
  | 'token'

const S = { fill: 'none', stroke: 'currentColor', strokeWidth: 1.6, strokeLinecap: 'round', strokeLinejoin: 'round' } as const

const GLYPHS: Record<GlyphName, ReactNode> = {
  cube: <><path d="M12 3 20 7.5v9L12 21 4 16.5v-9L12 3Z" {...S} /><path d="M4 7.5 12 12l8-4.5M12 12v9" {...S} /></>,
  pod: <><path d="M12 3 20 7.5v9L12 21 4 16.5v-9L12 3Z" {...S} /><circle cx="12" cy="12" r="3.2" {...S} /></>,
  helm: <><circle cx="12" cy="12" r="7.5" {...S} /><circle cx="12" cy="12" r="2.2" {...S} /><path d="M12 4.5v3M12 16.5v3M4.5 12h3M16.5 12h3" {...S} /></>,
  nodes: <><circle cx="6" cy="6" r="2.2" {...S} /><circle cx="18" cy="7" r="2.2" {...S} /><circle cx="12" cy="18" r="2.2" {...S} /><path d="M7.6 7.5 10.6 16M16.6 8.6 13.4 16M8 6.4h8" {...S} /></>,
  gauge: <><path d="M4 16a8 8 0 0 1 16 0" {...S} /><path d="M12 16 16 10" {...S} /><circle cx="12" cy="16" r="1.1" {...S} /></>,
  cloud: <><path d="M7 18h10a3.5 3.5 0 0 0 .3-6.98A5 5 0 0 0 7.2 10.2 3.4 3.4 0 0 0 7 18Z" {...S} /></>,
  server: <><rect x="4" y="4" width="16" height="7" rx="1.4" {...S} /><rect x="4" y="13" width="16" height="7" rx="1.4" {...S} /><path d="M7.5 7.5h.01M7.5 16.5h.01" {...S} /></>,
  terminal: <><rect x="3.5" y="5" width="17" height="14" rx="1.6" {...S} /><path d="M7 10l3 2.5L7 15M12.5 15.5H16" {...S} /></>,
  layers: <><path d="M12 3 21 8l-9 5-9-5 9-5Z" {...S} /><path d="M3 13l9 5 9-5" {...S} /></>,
  database: <><ellipse cx="12" cy="6" rx="7" ry="3" {...S} /><path d="M5 6v12c0 1.66 3.13 3 7 3s7-1.34 7-3V6M5 12c0 1.66 3.13 3 7 3s7-1.34 7-3" {...S} /></>,
  flow: <><circle cx="6" cy="12" r="2.2" {...S} /><circle cx="18" cy="12" r="2.2" {...S} /><path d="M8.2 12h7.6M12.5 9l3.3 3-3.3 3" {...S} /></>,
  bolt: <><path d="M13 3 5 13h5l-1 8 8-10h-5l1-8Z" {...S} /></>,
  shield: <><path d="M12 3 19 6v5c0 4.5-3 7.5-7 9-4-1.5-7-4.5-7-9V6l7-3Z" {...S} /><path d="M9 12l2 2 4-4" {...S} /></>,
  lock: <><rect x="5" y="10.5" width="14" height="9" rx="1.6" {...S} /><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5" {...S} /></>,
  key: <><circle cx="8" cy="8" r="3.5" {...S} /><path d="M10.5 10.5 20 20M16 16l2-2M18 18l2-2" {...S} /></>,
  scan: <><path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2M4 12h16" {...S} /></>,
  braces: <><path d="M9 4c-2 0-2.5 1-2.5 3S6 11 4.5 12C6 13 6.5 14 6.5 17S7 20 9 20M15 4c2 0 2.5 1 2.5 3S18 11 19.5 12C18 13 17.5 14 17.5 17S17 20 15 20" {...S} /></>,
  cpu: <><rect x="7" y="7" width="10" height="10" rx="1.4" {...S} /><path d="M10 3.5v3M14 3.5v3M10 17.5v3M14 17.5v3M3.5 10h3M3.5 14h3M17.5 10h3M17.5 14h3" {...S} /></>,
  branch: <><circle cx="7" cy="6" r="2.1" {...S} /><circle cx="7" cy="18" r="2.1" {...S} /><circle cx="17" cy="9" r="2.1" {...S} /><path d="M7 8.1v7.8M7 12h6a2 2 0 0 0 2-2V11" {...S} /></>,
  package: <><path d="M12 3 20 7.5v9L12 21 4 16.5v-9L12 3Z" {...S} /><path d="M8 5.2 16 9.8M20 7.5 12 12 4 7.5" {...S} /></>,
  ruler: <><rect x="3" y="8" width="18" height="8" rx="1.3" transform="rotate(0 12 12)" {...S} /><path d="M7 8v3M11 8v4M15 8v3M19 8v4" {...S} /></>,
  graph: <><circle cx="6" cy="17" r="2" {...S} /><circle cx="12" cy="7" r="2" {...S} /><circle cx="18" cy="15" r="2" {...S} /><path d="M7.6 15.6 10.6 8.6M13.7 8.1 16.4 13.3" {...S} /></>,
  spark: <><path d="M12 3v4M12 17v4M3 12h4M17 12h4M6.5 6.5l2.5 2.5M15 15l2.5 2.5M17.5 6.5 15 9M9 15l-2.5 2.5" {...S} /><circle cx="12" cy="12" r="2.4" {...S} /></>,
  token: <><rect x="4" y="9" width="5" height="6" rx="1.2" {...S} /><rect x="10.5" y="9" width="3.5" height="6" rx="1.2" {...S} /><rect x="15.5" y="9" width="4.5" height="6" rx="1.2" {...S} /></>,
}

/** Rend un glyphe par son nom, dans un SVG 24×24 coloré en `currentColor`. */
export function Glyph({ name }: { name: GlyphName }) {
  return (
    <svg viewBox="0 0 24 24" width="100%" height="100%" aria-hidden="true">
      {GLYPHS[name]}
    </svg>
  )
}
