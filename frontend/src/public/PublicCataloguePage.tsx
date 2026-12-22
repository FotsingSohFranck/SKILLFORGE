import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { getRoadmap, listRoadmaps } from '../api/catalogue'
import type { RoadmapSummary } from '../api/types'
import { AsyncSection } from '../components/AsyncSection'
import { Badge } from '../components/Badge'
import { Button } from '../components/Button'
import { Card } from '../components/Card'
import { IconBook, IconClock } from '../components/icons'
import { IllustrationEmpty } from '../components/illustrations'
import { Input } from '../components/Input'
import { TrackBadge } from '../components/TrackBadge'
import { TrackCover } from '../components/TrackCover'
import { trackCategory } from '../trackMeta'
import { useAsync } from '../hooks/useAsync'
import { PublicShell } from './PublicShell'
import { useSeo } from './seo'
import styles from './PublicCataloguePage.module.css'

interface NodeMeta {
  nodes: number
  minutes: number
}

interface CatalogueData {
  roadmaps: RoadmapSummary[]
  metaByRoadmap: Map<string, NodeMeta>
}

async function loadCatalogue(query: string): Promise<CatalogueData> {
  const roadmaps = await listRoadmaps(query)
  // Méta (nœuds + durée) : graphes chargés en parallèle, best-effort (public, lecture seule).
  const graphs = await Promise.all(roadmaps.map((r) => getRoadmap(r.slug).catch(() => null)))
  const metaByRoadmap = new Map<string, NodeMeta>()
  graphs.forEach((g) => {
    if (!g) return
    const minutes = g.nodes.reduce((sum, n) => sum + (n.estimatedMinutes ?? 0), 0)
    metaByRoadmap.set(g.roadmap.id, { nodes: g.nodes.length, minutes })
  })
  return { roadmaps, metaByRoadmap }
}

function formatDuration(minutes: number): string {
  if (minutes <= 0) return ''
  if (minutes < 60) return `${minutes} min`
  return `~${Math.round(minutes / 60)} h`
}

type Filter = 'all' | 'track' | 'cert'

const FILTERS: { key: Filter; label: string }[] = [
  { key: 'all', label: 'Tous' },
  { key: 'track', label: 'Parcours' },
  { key: 'cert', label: 'Certifications' },
]

export function PublicCataloguePage() {
  const navigate = useNavigate()
  const [term, setTerm] = useState('')
  const [query, setQuery] = useState('')
  const [filter, setFilter] = useState<Filter>('all')

  const state = useAsync(() => loadCatalogue(query), [query])

  useSeo({
    title: 'Parcours — SkillForge',
    description:
      'Explore tous les parcours SkillForge : backend, Kubernetes, Docker, Terraform, AWS, Rust, sécurité des API et préparations aux certifications KCNA, CKA et CKAD.',
    canonicalPath: '/parcours',
  })

  // Recherche instantanée (debounce).
  useEffect(() => {
    const t = setTimeout(() => setQuery(term.trim()), 300)
    return () => clearTimeout(t)
  }, [term])

  return (
    <PublicShell>
      <div className={styles.page}>
        <header className={styles.head}>
          <h1 className={styles.title}>Nos parcours</h1>
          <p className={styles.lead}>
            De débutant à professionnel. Explore librement — crée un compte gratuit quand tu veux commencer.
          </p>
        </header>

        <div className={styles.toolbar}>
          <Input
            label="Rechercher un parcours"
            placeholder="Backend, Docker, Kubernetes…"
            value={term}
            onChange={(e) => setTerm(e.target.value)}
            className={styles.searchField}
          />
          <div className={styles.filters} role="tablist" aria-label="Filtres">
            {FILTERS.map((f) => (
              <button
                key={f.key}
                type="button"
                role="tab"
                aria-selected={filter === f.key}
                className={[styles.chip, filter === f.key ? styles.chipActive : ''].filter(Boolean).join(' ')}
                onClick={() => setFilter(f.key)}
              >
                {f.label}
              </button>
            ))}
          </div>
        </div>

        <AsyncSection
          state={state}
          empty={
            <div className={styles.emptyState}>
              <IllustrationEmpty width={200} />
              <p className={styles.empty}>Aucun parcours ne correspond à ta recherche.</p>
            </div>
          }
        >
          {({ roadmaps, metaByRoadmap }) => {
            const filtered = roadmaps.filter((r) => {
              if (filter === 'track') return r.kind !== 'CERTIFICATION'
              if (filter === 'cert') return r.kind === 'CERTIFICATION'
              return true
            })
            if (filtered.length === 0) {
              return <p className={styles.empty}>Aucun parcours dans cette catégorie.</p>
            }

            const groups = new Map<string, RoadmapSummary[]>()
            filtered.forEach((r) => {
              const cat = trackCategory(r.slug, r.kind)
              const list = groups.get(cat) ?? []
              list.push(r)
              groups.set(cat, list)
            })

            return (
              <div className={styles.groups}>
                {[...groups.entries()].map(([category, list]) => (
                  <section key={category} className={styles.group}>
                    <h2 className={styles.groupTitle}>{category}</h2>
                    <div className={styles.grid}>
                      {list.map((roadmap) => {
                        const meta = metaByRoadmap.get(roadmap.id)
                        const to = `/parcours/${roadmap.slug}`
                        return (
                          <Card
                            key={roadmap.id}
                            className={`sf-lift ${styles.cardClickable}`}
                            role="link"
                            tabIndex={0}
                            aria-label={`Voir le parcours ${roadmap.title}`}
                            onClick={() => navigate(to)}
                            onKeyDown={(ev) => {
                              if (ev.key === 'Enter' || ev.key === ' ') {
                                ev.preventDefault()
                                navigate(to)
                              }
                            }}
                            media={<TrackCover slug={roadmap.slug} />}
                            title={
                              <div className={styles.cardHead}>
                                <TrackBadge slug={roadmap.slug} title={roadmap.title} size={32} />
                                <span className={styles.cardTitleText}>{roadmap.title}</span>
                                {roadmap.kind === 'CERTIFICATION' && <Badge tone="secondary">Certif</Badge>}
                              </div>
                            }
                            footer={
                              <div
                                className={styles.actions}
                                onClick={(ev) => ev.stopPropagation()}
                                onKeyDown={(ev) => ev.stopPropagation()}
                                role="presentation"
                              >
                                <Button variant="ghost" size="sm" onClick={() => navigate(to)}>
                                  Détails
                                </Button>
                                <Button size="sm" onClick={() => navigate('/login?mode=register')}>
                                  Commencer
                                </Button>
                              </div>
                            }
                          >
                            <p className={styles.summary}>{roadmap.summary}</p>
                            <div className={styles.meta}>
                              {meta && meta.nodes > 0 && (
                                <span className={styles.metaItem}>
                                  <IconBook size={14} /> {meta.nodes} nœuds
                                </span>
                              )}
                              {meta && meta.minutes > 0 && (
                                <span className={styles.metaItem}>
                                  <IconClock size={14} /> {formatDuration(meta.minutes)}
                                </span>
                              )}
                            </div>
                          </Card>
                        )
                      })}
                    </div>
                  </section>
                ))}
              </div>
            )
          }}
        </AsyncSection>
      </div>
    </PublicShell>
  )
}
