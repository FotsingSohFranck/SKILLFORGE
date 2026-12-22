import type { ReactNode } from 'react'
import type { Section } from '../api/types'
import { Callout } from './Callout'
import { CodeBlock } from './CodeBlock'
import { ResponsiveImage } from './ResponsiveImage'
import { IconCheck, IconCross, IconInsight, IconWarning } from './icons'
import { MermaidDiagram } from './MermaidDiagram'
import { QuizRunner } from './QuizRunner'
import { deEmDash } from '../format'
import styles from './LessonSections.module.css'

/**
 * Rendu partagé des sections d'une leçon (prose, code, schéma, callout, exercice, quiz, image).
 * Extrait de `LessonPage` (SF-93e) pour pouvoir lire un cours **sans quitter la page**, p. ex.
 * dans le panneau « Consulter les cours » de la salle d'épreuve.
 */
export function LessonSections({ sections }: { sections: Section[] }) {
  const ordered = [...sections].sort((a, b) => a.position - b.position)
  return (
    <div className={styles.sections}>
      {ordered.map((section) => (
        <SectionView key={section.id} section={section} />
      ))}
    </div>
  )
}

/** Métadonnées d'affichage par type de section (étiquette + variante visuelle). */
const SECTION_KIND: Record<string, { label: string; kind: string }> = {
  CONCEPT: { label: 'Notion', kind: 'concept' },
  TEXT: { label: 'Notion', kind: 'concept' },
  CODE: { label: 'Code', kind: 'code' },
  DIAGRAM: { label: 'Schéma', kind: 'diagram' },
  EXERCISE: { label: 'Exercice', kind: 'exercise' },
  QUIZ: { label: 'Quiz', kind: 'quiz' },
  CALLOUT: { label: 'À retenir', kind: 'callout' },
  IMAGE: { label: 'Illustration', kind: 'image' },
}

function sectionKind(type: string) {
  return SECTION_KIND[type] ?? { label: 'Notion', kind: 'concept' }
}

/** Emojis du contenu → icônes SVG (aucun emoji ne doit s'afficher dans le front). */
function emojiIcon(token: string, key: number): ReactNode | null {
  switch (token) {
    case '👉':
      return <IconInsight key={key} className={styles.iconInsight} title="À noter" />
    case '⚠️':
    case '⚠':
      return <IconWarning key={key} className={styles.iconWarn} title="Attention" />
    case '✅':
    case '✔️':
    case '✓':
      return <IconCheck key={key} className={styles.iconOk} title="Correct" />
    case '❌':
    case '✗':
    case '✕':
      return <IconCross key={key} className={styles.iconKo} title="Incorrect" />
    default:
      return null
  }
}

function formatInline(raw: string): ReactNode[] {
  const text = deEmDash(raw)
  const nodes: ReactNode[] = []
  const regex = /(\*\*[^*]+\*\*|\*[^*\n]+\*|`[^`]+`|👉|⚠️|⚠|✅|✔️|✓|❌|✗|✕)/gu
  let last = 0
  let key = 0
  let match: RegExpExecArray | null
  while ((match = regex.exec(text)) !== null) {
    if (match.index > last) nodes.push(text.slice(last, match.index))
    const token = match[0]
    const icon = emojiIcon(token, key)
    if (icon) {
      nodes.push(icon)
      key++
    } else if (token.startsWith('**')) {
      nodes.push(<strong key={key++}>{token.slice(2, -2)}</strong>)
    } else if (token.startsWith('`')) {
      nodes.push(
        <code key={key++} className={styles.inlineCode}>
          {token.slice(1, -1)}
        </code>,
      )
    } else {
      nodes.push(<em key={key++}>{token.slice(1, -1)}</em>)
    }
    last = regex.lastIndex
  }
  if (last < text.length) nodes.push(text.slice(last))
  return nodes
}

const UL_LINE = /^\s*[-*]\s+(.*)$/
const OL_LINE = /^\s*\d+[.)]\s+(.*)$/

function renderBlock(block: string, keyBase: string): ReactNode[] {
  const lines = block.split('\n')
  const out: ReactNode[] = []
  let i = 0
  let k = 0
  while (i < lines.length) {
    if (UL_LINE.test(lines[i])) {
      const items: string[] = []
      while (i < lines.length && UL_LINE.test(lines[i])) {
        items.push(lines[i].replace(UL_LINE, '$1'))
        i++
      }
      out.push(
        <ul key={`${keyBase}-${k++}`} className={styles.list}>
          {items.map((it, j) => (
            <li key={j}>{formatInline(it)}</li>
          ))}
        </ul>,
      )
    } else if (OL_LINE.test(lines[i])) {
      const items: string[] = []
      let j = i
      while (j < lines.length && OL_LINE.test(lines[j])) {
        items.push(lines[j].replace(OL_LINE, '$1'))
        j++
      }
      if (items.length >= 2) {
        out.push(
          <ol key={`${keyBase}-${k++}`} className={styles.list}>
            {items.map((it, m) => (
              <li key={m}>{formatInline(it)}</li>
            ))}
          </ol>,
        )
        i = j
      } else {
        out.push(
          <p key={`${keyBase}-${k++}`} className={styles.paragraph}>
            {formatInline(lines[i].trim())}
          </p>,
        )
        i++
      }
    } else {
      const buff: string[] = []
      while (i < lines.length && !UL_LINE.test(lines[i]) && !OL_LINE.test(lines[i])) {
        if (lines[i].trim()) buff.push(lines[i].trim())
        i++
      }
      if (buff.length) {
        out.push(
          <p key={`${keyBase}-${k++}`} className={styles.paragraph}>
            {formatInline(buff.join(' '))}
          </p>,
        )
      }
    }
  }
  return out
}

/** Rend un corps de texte en blocs (séparés par lignes vides) : paragraphes, listes, formatage inline. */
function Prose({ text }: { text: string }) {
  const blocks = text
    .split(/\n{2,}/)
    .map((b) => b.replace(/\s+$/g, ''))
    .filter((b) => b.trim())
  return <>{blocks.flatMap((block, i) => renderBlock(block, `b${i}`))}</>
}

/** Rendu d'une section typée de leçon, dans une carte dont la variante dépend du type. */
function SectionView({ section }: { section: Section }) {
  const body = section.body ?? ''
  const meta = sectionKind(section.type)
  const anchor = `sec-${section.id}`

  const head = section.title ? (
    <div className={styles.sectionHead}>
      {meta.kind !== 'concept' && (
        <span className={styles.kindChip} data-kind={meta.kind}>
          {meta.label}
        </span>
      )}
      <h2 className={styles.sectionTitle}>{deEmDash(section.title)}</h2>
    </div>
  ) : null

  let inner: ReactNode
  switch (section.type) {
    case 'CODE':
      inner = <CodeBlock code={body} language={section.codeLanguage ?? 'java'} />
      break
    case 'CALLOUT':
      inner = (
        <Callout tone="info" title={section.title ?? undefined}>
          <Prose text={body} />
        </Callout>
      )
      break
    case 'DIAGRAM':
      inner =
        (section.diagramFormat ?? '').toUpperCase() === 'MERMAID' ? (
          <MermaidDiagram code={body} />
        ) : (
          <figure className={styles.diagram}>
            <pre className={styles.diagramBody}>{body}</pre>
            {section.diagramFormat && (
              <figcaption className={styles.diagramCaption}>
                Diagramme ({section.diagramFormat})
              </figcaption>
            )}
          </figure>
        )
      break
    case 'QUIZ':
      inner = section.quizId ? (
        <QuizRunner quizId={section.quizId} />
      ) : (
        <p className={styles.paragraph}>Quiz indisponible.</p>
      )
      break
    case 'EXERCISE':
      inner = (
        <>
          <Prose text={body} />
          {section.solution && (
            <details className={styles.solution}>
              <summary className={styles.solutionSummary}>Voir la solution</summary>
              <div className={styles.solutionBody}>
                <Prose text={section.solution} />
              </div>
            </details>
          )}
        </>
      )
      break
    case 'IMAGE':
      // body = chemin de l'image ; title = légende (facultative).
      inner = (
        <figure className={styles.figure}>
          <ResponsiveImage
            src={body}
            alt={section.title ?? ''}
            sizes="(max-width: 800px) 100vw, 760px"
            className={styles.figureImg}
          />
          {section.title && (
            <figcaption className={styles.figureCaption}>{deEmDash(section.title)}</figcaption>
          )}
        </figure>
      )
      break
    default:
      inner = <Prose text={body} />
  }

  return (
    <section id={anchor} className={styles.section} data-kind={meta.kind}>
      {section.type === 'CALLOUT' || section.type === 'IMAGE' ? (
        inner
      ) : (
        <>
          {head}
          {inner}
        </>
      )}
    </section>
  )
}
