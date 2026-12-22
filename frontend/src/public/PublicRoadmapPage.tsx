import { Link, useNavigate, useParams } from 'react-router-dom'
import { getCertification, getRoadmap } from '../api/catalogue'
import type { Certification, RoadmapGraph, RoadmapNode } from '../api/types'
import { AsyncSection } from '../components/AsyncSection'
import { Badge } from '../components/Badge'
import { Button } from '../components/Button'
import { IconBook, IconClock } from '../components/icons'
import { TrackBadge } from '../components/TrackBadge'
import { TrackCover } from '../components/TrackCover'
import { useAsync } from '../hooks/useAsync'
import { PublicShell } from './PublicShell'
import { useSeo } from './seo'
import styles from './PublicRoadmapPage.module.css'

interface DetailData {
  graph: RoadmapGraph
  cert: Certification | null
}

async function loadDetail(slug: string): Promise<DetailData> {
  const graph = await getRoadmap(slug)
  let cert: Certification | null = null
  if (graph.roadmap.kind === 'CERTIFICATION') {
    cert = await getCertification(slug).catch(() => null)
  }
  return { graph, cert }
}

function formatDuration(minutes: number): string {
  if (minutes <= 0) return ''
  if (minutes < 60) return `${minutes} min`
  return `~${Math.round(minutes / 60)} h`
}

export function PublicRoadmapPage() {
  const { slug = '' } = useParams()
  const navigate = useNavigate()
  const state = useAsync(() => loadDetail(slug), [slug])

  const roadmap = state.data?.graph.roadmap
  useSeo({
    title: roadmap ? `${roadmap.title} — SkillForge` : 'Parcours — SkillForge',
    description: roadmap?.summary ?? 'Découvre ce parcours SkillForge, du débutant au niveau professionnel.',
    canonicalPath: `/parcours/${slug}`,
    jsonLd: roadmap
      ? {
          '@context': 'https://schema.org',
          '@type': 'Course',
          name: roadmap.title,
          description: roadmap.summary,
          provider: { '@type': 'Organization', name: 'SkillForge' },
        }
      : null,
  })

  return (
    <PublicShell>
      <div className={styles.page}>
        <AsyncSection state={state}>
          {({ graph, cert }) => {
            const { roadmap: r, phases, nodes } = graph
            const totalMinutes = nodes.reduce((s, n) => s + (n.estimatedMinutes ?? 0), 0)
            const isCert = r.kind === 'CERTIFICATION'
            const byPhase = new Map<string, RoadmapNode[]>()
            nodes.forEach((n) => {
              const list = byPhase.get(n.phaseId) ?? []
              list.push(n)
              byPhase.set(n.phaseId, list)
            })
            const orderedPhases = [...phases].sort((a, b) => a.position - b.position)

            return (
              <>
                <nav className={styles.crumbs}>
                  <Link to="/parcours">Parcours</Link>
                  <span aria-hidden="true">/</span>
                  <span>{r.title}</span>
                </nav>

                <header className={styles.hero}>
                  <div className={styles.heroCover}>
                    <TrackCover slug={r.slug} />
                  </div>
                  <div className={styles.heroBody}>
                    <div className={styles.heroHead}>
                      <TrackBadge slug={r.slug} title={r.title} size={40} />
                      <div>
                        {isCert && <Badge tone="secondary">Certification</Badge>}
                        <h1 className={styles.title}>{r.title}</h1>
                      </div>
                    </div>
                    <p className={styles.summary}>{r.summary}</p>
                    <div className={styles.meta}>
                      <span className={styles.metaItem}>
                        <IconBook size={16} /> {nodes.length} nœuds
                      </span>
                      {totalMinutes > 0 && (
                        <span className={styles.metaItem}>
                          <IconClock size={16} /> {formatDuration(totalMinutes)}
                        </span>
                      )}
                      <span className={styles.metaItem}>{orderedPhases.length} phases</span>
                    </div>
                    <div className={styles.ctas}>
                      <Button onClick={() => navigate('/login?mode=register')}>Commencer ce parcours</Button>
                      <Button variant="ghost" onClick={() => navigate('/parcours')}>
                        Tous les parcours
                      </Button>
                    </div>
                    <p className={styles.note}>Gratuit — crée un compte pour suivre ta progression.</p>
                  </div>
                </header>

                {cert && (
                  <section className={styles.cert}>
                    <h2 className={styles.sectionTitle}>Examen {cert.code}</h2>
                    <div className={styles.certMeta}>
                      <span>Format : {cert.examFormat}</span>
                      <span>Durée : {cert.durationMinutes} min</span>
                      {cert.passingScore != null && <span>Score requis : {cert.passingScore} %</span>}
                    </div>
                    {cert.domains.length > 0 && (
                      <ul className={styles.domains}>
                        {[...cert.domains]
                          .sort((a, b) => a.position - b.position)
                          .map((d) => (
                            <li key={d.id}>
                              <span>{d.name}</span>
                              <span className={styles.weight}>{Math.round(d.weight * 100)} %</span>
                            </li>
                          ))}
                      </ul>
                    )}
                  </section>
                )}

                <section className={styles.program}>
                  <h2 className={styles.sectionTitle}>Au programme</h2>
                  <div className={styles.phases}>
                    {orderedPhases.map((phase, i) => {
                      const phaseNodes = (byPhase.get(phase.id) ?? []).sort((a, b) => a.position - b.position)
                      return (
                        <div key={phase.id} className={styles.phase}>
                          <div className={styles.phaseHead}>
                            <span className={styles.phaseNum}>{i + 1}</span>
                            <h3 className={styles.phaseTitle}>{phase.title}</h3>
                          </div>
                          <ul className={styles.nodeList}>
                            {phaseNodes.map((n) => (
                              <li key={n.id} className={styles.node}>
                                <span className={styles.nodeTitle}>{n.title}</span>
                                {n.summary && <span className={styles.nodeSummary}>{n.summary}</span>}
                              </li>
                            ))}
                          </ul>
                        </div>
                      )
                    })}
                  </div>
                </section>

                <section className={styles.bottomCta}>
                  <h2 className={styles.bottomTitle}>Prêt à commencer {r.title} ?</h2>
                  <Button onClick={() => navigate('/login?mode=register')}>Créer un compte gratuit</Button>
                </section>
              </>
            )
          }}
        </AsyncSection>
      </div>
    </PublicShell>
  )
}
