import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import type { Announcement } from '../api/types'
import { useAuth } from '../auth/authStore'
import { ResponsiveImage } from '../components/ResponsiveImage'
import { ThemeToggle } from '../components/ThemeToggle'
import { fetchPublicAnnouncement } from '../public/announcement'
import { useSeo } from '../public/seo'
import styles from './LandingPage.module.css'
import {
  DEVICON_BASE,
  ECOSYSTEM_PILLARS,
  FEATURED,
  LANDING_PATHS,
  LANDING_TECH,
  MEGA_MENUS,
  OBJECTIVE_CARDS,
  STATS,
  landingImg,
} from './landingData'

/** Marque hexagonale SkillForge (même SVG que l'app). */
function HexLogo({ size = 29, dark = false }: { size?: number; dark?: boolean }) {
  const outer = dark ? '#fff' : 'var(--color-primary)'
  const inner = dark ? '#1d1d1f' : 'var(--color-on-primary)'
  return (
    <svg viewBox="0 0 24 24" width={size} height={size} fill="none" aria-hidden="true">
      <path d="M12 2 3 7v10l9 5 9-5V7l-9-5Z" fill={outer} />
      <path d="M12 7 7 9.5v5L12 17l5-2.5v-5L12 7Z" fill={inner} opacity="0.9" />
    </svg>
  )
}

/** Révèle les éléments [data-reveal] à l'entrée dans le viewport. */
function useReveal() {
  useEffect(() => {
    const els = Array.from(document.querySelectorAll('[data-reveal]'))
    if (!('IntersectionObserver' in window) || els.length === 0) {
      els.forEach((el) => el.setAttribute('data-shown', ''))
      return
    }
    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach((e) => {
          if (e.isIntersecting) {
            e.target.setAttribute('data-shown', '')
            io.unobserve(e.target)
          }
        })
      },
      { rootMargin: '0px 0px -10% 0px', threshold: 0.08 },
    )
    els.forEach((el) => io.observe(el))
    return () => io.disconnect()
  }, [])
}

function PillarIcon({ name }: { name: string }) {
  const common = {
    width: 28,
    height: 28,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: '#fff',
    strokeWidth: 2,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
    'aria-hidden': true,
  }
  switch (name) {
    case 'Parcours':
      return (
        <svg {...common}>
          <circle cx="5" cy="19" r="2" />
          <circle cx="19" cy="5" r="2" />
          <path d="M7 19h6a4 4 0 0 0 4-4V7" />
        </svg>
      )
    case 'Nœuds':
      return (
        <svg {...common}>
          <circle cx="5" cy="6" r="2" />
          <circle cx="19" cy="6" r="2" />
          <circle cx="12" cy="18" r="2" />
          <path d="M6.5 7.5 11 16M17.5 7.5 13 16" />
        </svg>
      )
    case 'Évaluations':
      return (
        <svg {...common}>
          <rect x="6" y="4" width="12" height="17" rx="2" />
          <path d="M9 4h6v3H9z" />
          <path d="M9 13l2 2 4-4" />
        </svg>
      )
    default:
      return (
        <svg {...common}>
          <path d="M7 4h10v4a5 5 0 0 1-10 0z" />
          <path d="M7 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3" />
          <path d="M10 15h4M9 20h6M12 15v5" />
        </svg>
      )
  }
}

/** Petites icônes inline pour les pills tech sans logo devicon. */
function TechSvg({ kind }: { kind: 'lock' | 'sparkle' }) {
  if (kind === 'lock') {
    return (
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <rect x="3" y="11" width="18" height="11" rx="2" />
        <path d="M7 11V7a5 5 0 0 1 10 0v4" />
      </svg>
    )
  }
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M12 2l1.8 4.6L18.5 8l-4.7 1.4L12 14l-1.8-4.6L5.5 8l4.7-1.4L12 2Z" />
      <path d="M19 14l.9 2.3L22 17l-2.1.7L19 20l-.9-2.3L16 17l2.1-.7L19 14Z" />
    </svg>
  )
}

function PathsCarousel() {
  const n = LANDING_PATHS.length
  // 2 clones en fin de piste : couvrent le léger dépassement du rebond + boucle sans couture.
  const slides = [...LANDING_PATHS, LANDING_PATHS[0], LANDING_PATHS[1]]
  const [index, setIndex] = useState(0)
  const [animate, setAnimate] = useState(true)
  const [reduced, setReduced] = useState(false)
  const pausedRef = useRef(false)

  // Lecture auto : une carte reste ~5 s (le temps de la lire), puis passe à la suivante.
  useEffect(() => {
    const r = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    setReduced(r)
    if (r) return
    const id = window.setInterval(() => {
      if (!pausedRef.current) setIndex((i) => i + 1)
    }, 5000)
    return () => window.clearInterval(id)
  }, [])

  // Arrivé sur le clone de tête, on revient à 0 sans animation (raccord invisible).
  const onEnd = () => {
    if (index >= n) {
      setAnimate(false)
      setIndex((i) => i - n)
    }
  }
  useEffect(() => {
    if (animate) return
    const r = requestAnimationFrame(() => requestAnimationFrame(() => setAnimate(true)))
    return () => cancelAnimationFrame(r)
  }, [animate])

  const go = (dir: number) => {
    if (dir === -1 && index <= 0) {
      setAnimate(false)
      setIndex(n - 1)
      return
    }
    setIndex((i) => i + dir)
  }

  const dot = ((index % n) + n) % n
  const transition = !animate || reduced ? 'none' : 'transform 0.72s cubic-bezier(0.34, 1.56, 0.64, 1)'

  return (
    <div
      className={styles.slider}
      data-reveal
      onPointerEnter={() => {
        pausedRef.current = true
      }}
      onPointerLeave={() => {
        pausedRef.current = false
      }}
    >
      <div
        className={styles.sliderTrack}
        style={{ transform: `translateX(-${index * 100}%)`, transition }}
        onTransitionEnd={onEnd}
      >
        {slides.map((p, i) => (
          <Link
            key={`${p.slug}-${i}`}
            to={`/parcours/${p.slug}`}
            className={styles.fullSlide}
            aria-hidden={i >= n || undefined}
            tabIndex={i >= n ? -1 : undefined}
          >
            <div className={styles.slideCover}>
              <div className={styles.slideCoverImg} style={{ backgroundImage: `url(${landingImg(p.cover)})` }} />
              <div className={styles.slideCoverVeil} />
              <div className={styles.slideCoverInner}>
                <span className={styles.slideTag}>{p.category === 'Certification' ? 'CERTIFICATION' : 'PARCOURS'}</span>
                <div className={styles.slideCoverName}>{p.name}</div>
              </div>
            </div>
            <div className={styles.slideBody}>
              <div className={styles.slideMeta}>
                {p.category} · {p.nodes} nœuds
              </div>
              <h3 className={styles.slideTitle}>{p.outcome}</h3>
              <p className={styles.slideBlurb}>{p.blurb}</p>
              <span className={styles.slideCta}>En savoir plus</span>
            </div>
          </Link>
        ))}
      </div>
      <button className={`${styles.arrowBtn} ${styles.arrowPrev}`} onClick={() => go(-1)} aria-label="Précédent">
        ‹
      </button>
      <button className={`${styles.arrowBtn} ${styles.arrowNext}`} onClick={() => go(1)} aria-label="Suivant">
        ›
      </button>
      <div className={styles.dots}>
        {LANDING_PATHS.map((p, i) => (
          <button
            key={p.slug}
            type="button"
            className={`${styles.dot} ${i === dot ? styles.dotActive : ''}`}
            onClick={() => setIndex(i)}
            aria-label={`Aller au parcours ${i + 1}`}
          />
        ))}
      </div>
    </div>
  )
}

export function LandingPage() {
  useReveal()
  useSeo({
    title: 'SkillForge — De débutant à professionnel',
    description:
      'Plateforme d’apprentissage technique : 19 parcours guidés en graphe (backend, Kubernetes, Docker, Terraform, AWS, Rust, sécurité des API), maîtrise adaptative, labs exécutables et préparation aux certifications KCNA, CKA et CKAD.',
    canonicalPath: '/',
  })

  // Vitrine consciente de l'état connecté : les CTA d'inscription deviennent un accès direct.
  const isAuthed = useAuth((s) => s.status === 'authenticated')
  const primaryCtaTo = isAuthed ? '/dashboard' : '/login?mode=register'
  const primaryCtaLabel = isAuthed ? 'Accéder à mon espace' : 'Commencer gratuitement'

  // Méga-menu : un seul panneau de verre persistant. On mémorise l'item survolé
  // (activeMenu) et le dernier affiché (lastMenu) pour que le contenu reste pendant
  // la fermeture ; la continuité vient du panneau qui ne se démonte pas entre items.
  // Bannière d'annonce configurable (Lot B) : valeur par défaut immédiate (évite le flash),
  // écrasée par la valeur serveur. En cas d'échec réseau, on garde le défaut.
  const [announce, setAnnounce] = useState<Announcement>({
    enabled: true,
    message: '✦ Nouveau — les épreuves de maîtrise adaptatives sont disponibles sur tous les parcours.',
    linkLabel: 'Découvrir',
    linkHref: '#parcours',
  })
  useEffect(() => {
    fetchPublicAnnouncement()
      .then(setAnnounce)
      .catch(() => {})
  }, [])

  const [activeMenu, setActiveMenu] = useState<number | null>(null)
  const [lastMenu, setLastMenu] = useState(0)
  const menuCloseTimer = useRef<number | undefined>(undefined)
  const openMenu = (i: number) => {
    window.clearTimeout(menuCloseTimer.current)
    setActiveMenu(i)
    setLastMenu(i)
  }
  const closeMenuSoon = () => {
    window.clearTimeout(menuCloseTimer.current)
    menuCloseTimer.current = window.setTimeout(() => setActiveMenu(null), 120)
  }
  const megaM = MEGA_MENUS[lastMenu]

  return (
    <div className={styles.page} id="top">
      {/* Annonce (configurable en admin, Lot B) */}
      {announce.enabled && announce.message && (
        <div className={styles.announce}>
          {announce.message}
          {announce.linkHref && announce.linkLabel && (
            <>
              {' '}
              <a href={announce.linkHref} className={styles.announceLink}>
                {announce.linkLabel} →
              </a>
            </>
          )}
        </div>
      )}

      {/* Navigation + méga-menus */}
      <header className={styles.nav}>
        <div className={styles.navInner}>
          <Link to="/" className={styles.brand}>
            <HexLogo />
            SkillForge
          </Link>
          <div
            className={styles.megaWrap}
            onMouseLeave={closeMenuSoon}
            onBlur={(e) => {
              if (!e.currentTarget.contains(e.relatedTarget as Node)) setActiveMenu(null)
            }}
          >
            <nav className={styles.mega} aria-label="Navigation principale">
              {MEGA_MENUS.map((m, i) => (
                <button
                  key={m.label}
                  type="button"
                  className={styles.mt}
                  data-active={activeMenu === i}
                  aria-haspopup="true"
                  aria-expanded={activeMenu === i}
                  onMouseEnter={() => openMenu(i)}
                  onFocus={() => openMenu(i)}
                >
                  {m.label}
                </button>
              ))}
            </nav>
            {/* Panneau unique : reste monté ; seul son contenu (clé lastMenu) se fond. */}
            <div
              className={styles.mp}
              data-open={activeMenu !== null}
              aria-hidden={activeMenu === null}
              onMouseEnter={() => openMenu(lastMenu)}
            >
              <div className={styles.mpIn} key={lastMenu}>
                <div
                  className={styles.mpCols}
                  style={megaM.colsTemplate ? { gridTemplateColumns: megaM.colsTemplate } : undefined}
                >
                  {megaM.cols.map((l) =>
                    l.to ? (
                      <Link key={l.title} to={l.to} className={styles.mpi}>
                        <strong>{l.title}</strong>
                        <span>{l.sub}</span>
                      </Link>
                    ) : (
                      <a key={l.title} href={l.href} className={styles.mpi}>
                        <strong>{l.title}</strong>
                        <span>{l.sub}</span>
                      </a>
                    ),
                  )}
                </div>
                {megaM.feature &&
                  (megaM.feature.to ? (
                    <Link to={megaM.feature.to} className={styles.mpFeat}>
                      <ResponsiveImage src={megaM.feature.img} alt="" className={styles.mpFeatImg} sizes="200px" />
                      <div className={styles.mpFeatBody}>
                        <span className={styles.mpEye}>{megaM.feature.eyebrow}</span>
                        <div className={styles.mpFeatTitle}>{megaM.feature.title}</div>
                        <div className={styles.mpFeatCta}>{megaM.feature.cta}</div>
                      </div>
                    </Link>
                  ) : (
                    <a href={megaM.feature.href} className={styles.mpFeat}>
                      <ResponsiveImage src={megaM.feature.img} alt="" className={styles.mpFeatImg} sizes="200px" />
                      <div className={styles.mpFeatBody}>
                        <span className={styles.mpEye}>{megaM.feature.eyebrow}</span>
                        <div className={styles.mpFeatTitle}>{megaM.feature.title}</div>
                        <div className={styles.mpFeatCta}>{megaM.feature.cta}</div>
                      </div>
                    </a>
                  ))}
              </div>
            </div>
          </div>
          <div className={styles.navCtas}>
            <ThemeToggle />
            {isAuthed ? (
              <Link to="/dashboard" className={styles.navCta} viewTransition>
                Accéder à mon espace
              </Link>
            ) : (
              <>
                <Link to="/login" className={styles.navSignin} viewTransition>
                  Se connecter
                </Link>
                <Link to="/login?mode=register" className={styles.navCta} viewTransition>
                  Commencer gratuitement
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className={styles.hero}>
        <div className={styles.heroInner}>
          <div className={styles.heroText} data-reveal>
            <span className={styles.heroBadge}>Plateforme d'apprentissage technique</span>
            <h1 className={styles.h1}>Apprends la haute disponibilité.</h1>
            <p className={styles.heroSub}>
              Des parcours guidés en graphe, une maîtrise adaptative qui s'ajuste à toi, des labs exécutables et des
              défis immersifs. De la compétence qui tient, pas de la théorie en surface.
            </p>
            <div className={styles.heroCtas}>
              <Link to={primaryCtaTo} className={styles.ctaPrimary} viewTransition>
                {primaryCtaLabel}
              </Link>
              <Link to="/parcours" className={styles.ctaSecondary} viewTransition>
                Explorer les parcours
              </Link>
            </div>
            <div className={styles.heroMeta}>
              <span>19 parcours</span>
              <span>•</span>
              <span>Certifs KCNA · CKA · CKAD</span>
              <span>•</span>
              <span>100 % gratuit</span>
            </div>
          </div>
          <div className={styles.heroMedia} data-reveal>
            <ResponsiveImage className={styles.heroImg} src={landingImg('hero')} alt="Aperçu de l'application SkillForge" sizes="(max-width: 900px) 100vw, 600px" loading="eager" />
          </div>
        </div>
      </section>

      {/* Contenus à la une */}
      <section className={styles.featuredSection}>
        <div className={styles.featuredGrid} data-reveal>
          {FEATURED.map((f) => (
            <Link key={f.title} to="/parcours" className={styles.featCard}>
              <ResponsiveImage src={f.img} alt="" className={styles.featImg} sizes="(max-width: 700px) 100vw, 360px" />
              <div className={styles.featBody}>
                <span className={styles.featBadge}>{f.badge}</span>
                <h3 className={styles.featTitle}>{f.title}</h3>
              </div>
            </Link>
          ))}
        </div>
      </section>

      {/* Mission */}
      <section className={styles.mission}>
        <h2 className={styles.missionH2} data-reveal>
          La plateforme la plus exigeante pour <span className={styles.accent}>vraiment</span> monter en compétence.
        </h2>
      </section>

      {/* Chiffres */}
      <section className={styles.statsBand}>
        <div className={styles.statsInner} data-reveal>
          <p className={styles.statsLead}>On aime les chiffres. En voici quelques-uns qu'on aime bien.</p>
          <div className={styles.statsGrid}>
            {STATS.map((s) => (
              <div key={s.label}>
                <div className={styles.statValue}>{s.value}</div>
                <div className={styles.statLabel}>{s.label}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Objectifs */}
      <section className={styles.section} id="objectifs">
        <h2 className={styles.h2} data-reveal>
          Un parcours pour chaque objectif
        </h2>
        <p className={styles.lead} data-reveal>
          Quel que soit ton point de départ et là où tu veux aller.
        </p>
        <div className={styles.objGrid} data-reveal>
          {OBJECTIVE_CARDS.map((o) => (
            <div key={o.title} className={styles.objCard}>
              <ResponsiveImage src={o.img} alt={o.title} className={styles.objImg} sizes="(max-width: 700px) 100vw, 360px" />
              <div className={styles.objBody}>
                <h3 className={styles.objTitle}>{o.title}</h3>
                <p className={styles.objText}>{o.text}</p>
                <a href={o.href} className={styles.objLink}>
                  Voir comment →
                </a>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Écosystème (features) */}
      <section className={styles.section} id="ecosysteme">
        <div className={styles.features} data-reveal>
          <div className={styles.featuresImg}>
            <ResponsiveImage src={landingImg('servers')} alt="Infrastructure" sizes="(max-width: 900px) 100vw, 500px" />
          </div>
          <div className={styles.featuresText}>
            <h2 className={styles.h2Left}>Ce qu'on fait et que les LMS classiques ne font pas</h2>
            <ul className={styles.featureList}>
              <li><span className={styles.featureCheck}>✓</span><span><strong>Maîtrise adaptative</strong> par compétence (108 à 600 questions).</span></li>
              <li><span className={styles.featureCheck}>✓</span><span><strong>Labs exécutables</strong> dans un vrai terminal en conteneur.</span></li>
              <li><span className={styles.featureCheck}>✓</span><span><strong>Final Challenge</strong> immersif à parcours dynamique.</span></li>
              <li><span className={styles.featureCheck}>✓</span><span><strong>Parcours en graphe</strong> + reprise exacte, XP, niveaux, badges.</span></li>
            </ul>
          </div>
        </div>
      </section>

      {/* Brand */}
      <section className={styles.brandBand}>
        <h2 className={styles.brandBig} data-reveal>On voit grand, pour que tu vises haut.</h2>
      </section>

      {/* Notre écosystème (piliers) */}
      <section className={styles.pillarsBand}>
        <div className={styles.pillarsInner} data-reveal>
          <h2 className={styles.pillarsH2}>Notre écosystème</h2>
          <p className={styles.pillarsLead}>
            Parcours, nœuds, évaluations et défis forment un tout cohérent : de la première leçon jusqu'à la preuve de
            ta maîtrise.
          </p>
          <a href="#parcours" className={styles.ghostBtnLight}>
            Découvrir la plateforme
          </a>
          <div className={styles.pillarsRow}>
            {ECOSYSTEM_PILLARS.map((p) => (
              <div key={p.name} className={styles.pillar}>
                <div className={styles.arcWrap}>
                  <div
                    className={styles.arc}
                    style={{ background: `radial-gradient(circle 110px at 50% 50%, ${p.from} 0%, ${p.to} 100%)` }}
                  />
                </div>
                <div className={styles.pillarIcon}>
                  <PillarIcon name={p.name} />
                </div>
                <h3 className={styles.pillarName}>{p.name}</h3>
                <p className={styles.pillarSub}>
                  {p.line1}
                  <br />
                  {p.line2}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Technologies */}
      <section className={styles.techSection} id="certifs">
        <h2 className={styles.techH2} data-reveal>
          Les technologies que tu vas maîtriser
        </h2>
        <div className={styles.techRow} data-reveal>
          {LANDING_TECH.map((t) => (
            <span key={t.label} className={styles.pill}>
              {t.icon && <img src={`${DEVICON_BASE}/${t.icon}`} alt="" loading="lazy" />}
              {t.svg && <TechSvg kind={t.svg} />}
              {t.label}
            </span>
          ))}
        </div>
      </section>

      {/* Nos parcours (carrousel) */}
      <section className={styles.paths} id="parcours">
        <div className={styles.pathsInner}>
          <div className={styles.sectionHead} data-reveal>
            <h2 className={styles.h2}>Nos parcours</h2>
            <p className={styles.lead}>Chaque parcours te mène à un résultat concret.</p>
          </div>
        </div>
        <PathsCarousel />
      </section>

      {/* Prêt pour la suite ? */}
      <section className={styles.ready}>
        <div className={styles.readyShape} aria-hidden="true" />
        <div className={styles.readyInner} data-reveal>
          <h2 className={styles.readyTitle}>Prêt pour la suite ?</h2>
          <p className={styles.readyText}>
            Que tu débutes ou que tu vises une certification, on t'accompagne du premier nœud jusqu'à la maîtrise.
          </p>
          <p className={styles.readyText2}>Lance-toi. Sans pression, sans blabla.</p>
          <Link to={primaryCtaTo} className={styles.readyBtn} viewTransition>
            {primaryCtaLabel}
          </Link>
        </div>
      </section>

      {/* Footer */}
      <LandingFooter />
    </div>
  )
}

function LandingFooter() {
  return (
    <footer className={styles.footer}>
      <div className={styles.footerInner}>
        <div className={styles.footerCols}>
          <div className={styles.footerBrandCol}>
            <div className={styles.footerBrand}>
              <HexLogo dark />
              SkillForge
            </div>
            <div className={styles.footerAddr}>
              <div><b>Europe</b>[Adresse]<br />Paris, France</div>
              <div><b>Amérique du Nord</b>[Adresse]<br />[Ville], USA</div>
              <div><b>Afrique</b>[Adresse]<br />[Ville]</div>
            </div>
            <div className={styles.footerSocial}>
              <a href="#" aria-label="GitHub"><SocialIcon name="github" /></a>
              <a href="#" aria-label="X"><SocialIcon name="x" /></a>
              <a href="#" aria-label="LinkedIn"><SocialIcon name="linkedin" /></a>
              <a href="#" aria-label="YouTube"><SocialIcon name="youtube" /></a>
            </div>
          </div>
          <div className={styles.footerCol}>
            <div className={styles.ftHd}>Fonctionnalités</div>
            <a href="#ecosysteme">Parcours en graphe</a>
            <a href="#ecosysteme">Maîtrise adaptative</a>
            <a href="#ecosysteme">Labs exécutables</a>
            <a href="#ecosysteme">Final Challenge</a>
            <a href="#ecosysteme">Défis de code</a>
            <a href="#ecosysteme">Gamification</a>
            <a href="#certifs">Examens blancs</a>
          </div>
          <div className={styles.footerCol}>
            <div className={styles.ftHd}>Parcours</div>
            <Link to="/parcours/backend">Backend</Link>
            <Link to="/parcours/kubernetes">Kubernetes</Link>
            <Link to="/parcours/rust">Rust</Link>
            <Link to="/parcours/api-security">API Security</Link>
            <Link to="/parcours">Tous les parcours</Link>
            <div className={styles.ftHd} style={{ marginTop: 28 }}>Certifications</div>
            <Link to="/parcours/kcna">KCNA</Link>
            <Link to="/parcours/cka">CKA</Link>
            <Link to="/parcours/ckad">CKAD</Link>
          </div>
          <div className={styles.footerCol}>
            <div className={styles.ftHd}>Pour qui</div>
            <a href="#objectifs">Monter en compétence</a>
            <a href="#objectifs">Se certifier</a>
            <a href="#objectifs">Pratiquer</a>
            <div className={styles.ftHd} style={{ marginTop: 28 }}>Entreprise</div>
            <a href="#">À propos</a>
            <a href="#">Blog</a>
            <a href="#">Carrières</a>
            <a href="#">Contact</a>
          </div>
        </div>
        <div className={styles.footerLegal}>
          <div className={styles.footerPipes}>
            <a href="#">Confidentialité</a><span>|</span>
            <a href="#">Cookies</a><span>|</span>
            <a href="#">Ne pas vendre mes données</a><span>|</span>
            <a href="#">Mentions légales</a><span>|</span>
            <a href="#">Accessibilité</a><span>|</span>
            <a href="#">Statut</a>
          </div>
          <p className={styles.footerCopy}>© 2026 SkillForge. Tous droits réservés.</p>
        </div>
      </div>
      <div className={styles.footerMark} aria-hidden="true">
        SkillForge
      </div>
    </footer>
  )
}

function SocialIcon({ name }: { name: 'github' | 'x' | 'linkedin' | 'youtube' }) {
  const p = { width: 20, height: 20, viewBox: '0 0 24 24', fill: 'currentColor', 'aria-hidden': true }
  if (name === 'github')
    return (
      <svg {...p}>
        <path d="M12 .5a12 12 0 0 0-3.8 23.4c.6.1.8-.3.8-.6v-2c-3.3.7-4-1.6-4-1.6-.6-1.4-1.3-1.8-1.3-1.8-1.1-.7 0-.7 0-.7 1.2 0 1.8 1.2 1.8 1.2 1.1 1.8 2.8 1.3 3.5 1 .1-.8.4-1.3.8-1.6-2.7-.3-5.5-1.3-5.5-5.9 0-1.3.5-2.4 1.2-3.2 0-.3-.5-1.5.2-3.2 0 0 1-.3 3.3 1.2a11.5 11.5 0 0 1 6 0C17 5 18 5.3 18 5.3c.7 1.7.2 2.9.1 3.2.8.8 1.2 1.9 1.2 3.2 0 4.6-2.8 5.6-5.5 5.9.4.4.8 1.1.8 2.2v3.3c0 .3.2.7.8.6A12 12 0 0 0 12 .5Z" />
      </svg>
    )
  if (name === 'x')
    return (
      <svg {...p} width="18" height="18">
        <path d="M18.9 2H22l-7 8 8.2 11h-6.4l-5-6.6L6 21H2.9l7.5-8.6L2 2h6.6l4.5 6 5.8-6Zm-1.1 17h1.7L7.3 3.8H5.5L17.8 19Z" />
      </svg>
    )
  if (name === 'linkedin')
    return (
      <svg {...p}>
        <path d="M4.98 3.5a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5ZM3 9h4v12H3V9Zm7 0h3.8v1.7h.05c.5-.95 1.75-1.95 3.6-1.95 3.85 0 4.55 2.5 4.55 5.8V21H21v-5.3c0-1.26 0-2.9-1.76-2.9-1.77 0-2.04 1.37-2.04 2.8V21h-4V9Z" />
      </svg>
    )
  return (
    <svg {...p}>
      <path d="M23 7.5a3 3 0 0 0-2.1-2.1C19 5 12 5 12 5s-7 0-8.9.4A3 3 0 0 0 1 7.5 31 31 0 0 0 .6 12 31 31 0 0 0 1 16.5a3 3 0 0 0 2.1 2.1C5 19 12 19 12 19s7 0 8.9-.4a3 3 0 0 0 2.1-2.1A31 31 0 0 0 23.4 12 31 31 0 0 0 23 7.5ZM9.8 15.3V8.7l5.7 3.3-5.7 3.3Z" />
    </svg>
  )
}
