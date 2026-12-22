// Chargement + validation du contenu pivot authoré. Partagé par validate.mjs et ingest.mjs.

import { readFileSync, readdirSync, existsSync, statSync } from 'node:fs'
import { join, dirname, resolve, basename } from 'node:path'
import { fileURLToPath } from 'node:url'
import Ajv from 'ajv'

const HERE = dirname(fileURLToPath(import.meta.url))
const SCHEMA_DIR = join(HERE, '..', 'schemas')
export const DEFAULT_CONTENT = resolve(HERE, '..', '..', '..', 'content')

const ajv = new Ajv({ allErrors: true })
const loadSchema = (name) => JSON.parse(readFileSync(join(SCHEMA_DIR, name), 'utf8'))
const validators = {
  roadmap: ajv.compile(loadSchema('roadmap.schema.json')),
  nodeContent: ajv.compile(loadSchema('node-content.schema.json')),
  quiz: ajv.compile(loadSchema('quiz.schema.json')),
  challenge: ajv.compile(loadSchema('challenge.schema.json')),
  finalChallenge: ajv.compile(loadSchema('final-challenge.schema.json')),
  mastery: ajv.compile(loadSchema('mastery.schema.json')),
  exam: ajv.compile(loadSchema('exam.schema.json')),
  practical: ajv.compile(loadSchema('practical.schema.json')),
}

export function readJson(file) {
  return JSON.parse(readFileSync(file, 'utf8'))
}

export const listJson = (dir) =>
  existsSync(dir) ? readdirSync(dir).filter((f) => f.endsWith('.json')).map((f) => join(dir, f)) : []

export function listParcours(contentRoot, only) {
  if (!existsSync(contentRoot)) return []
  return readdirSync(contentRoot)
    .map((name) => join(contentRoot, name))
    .filter((p) => statSync(p).isDirectory())
    // Un parcours a forcément un roadmap.json : on ignore les dossiers utilitaires
    // (p. ex. content/challenge : GABARIT, schéma de référence, pivot d'exemple).
    .filter((p) => existsSync(join(p, 'roadmap.json')))
    .filter((p) => !only || basename(p) === only)
}

function dup(values) {
  const seen = new Set()
  const dups = new Set()
  for (const v of values) (seen.has(v) ? dups : seen).add(v)
  return [...dups]
}

/**
 * Valide un Final Challenge au-delà du schéma (miroir des règles dures de ScenarioValidator côté
 * backend) : cohérence compétences/pondérations (somme = 100), seuils, intégrité du graphe
 * (ids uniques, nœud initial existant, ≥1 terminal, transitions valides, atteignabilité BFS).
 * Renvoie la liste des messages d'erreur (vide = valide). Évite un aller-retour 422 à l'import.
 */
export function validateFinalChallengeGraph(d) {
  const errs = []
  const comps = new Set(d.competencies ?? [])

  // Compétences / pondérations.
  const weights = d.competencyWeights ?? {}
  let sum = 0
  for (const [k, v] of Object.entries(weights)) {
    if (!comps.has(k)) errs.push(`pondération pour une compétence inconnue : « ${k} »`)
    if (!Number.isInteger(v) || v <= 0) errs.push(`pondération invalide (> 0) pour « ${k} »`)
    else sum += v
  }
  for (const c of comps) if (!(c in weights)) errs.push(`pondération manquante pour « ${c} »`)
  if (sum !== 100) errs.push(`la somme des pondérations doit valoir 100 (actuelle : ${sum})`)

  // Seuils : 0 < renforce < pass <= 100.
  const { renforceThreshold: r, passThreshold: p } = d
  if (!(r > 0 && r < p && p <= 100)) {
    errs.push(`seuils invalides : attendu 0 < renforceThreshold < passThreshold <= 100 (reçu r=${r}, p=${p})`)
  }

  // Graphe.
  const nodes = d.nodes ?? []
  const ids = new Set()
  for (const n of nodes) {
    if (ids.has(n.id)) errs.push(`identifiant de nœud en double : « ${n.id} »`)
    ids.add(n.id)
  }
  if (!ids.has(d.initialNodeId)) errs.push(`initialNodeId « ${d.initialNodeId} » ne référence aucun nœud`)
  if (!nodes.some((n) => n.terminal)) errs.push('au moins un nœud terminal est requis')

  for (const n of nodes) {
    for (const c of n.competencies ?? []) if (!comps.has(c)) errs.push(`nœud ${n.id} : compétence inconnue « ${c} »`)
    if (!n.terminal) {
      if (!n.interactionType) errs.push(`nœud ${n.id} : interactionType requis (non terminal)`)
      if (!(n.choices ?? []).length) errs.push(`nœud ${n.id} : au moins un choix requis (non terminal)`)
      if (!(n.transitions ?? []).length) errs.push(`nœud ${n.id} : au moins une transition requise (non terminal)`)
    }
    const choiceIds = new Set()
    for (const ch of n.choices ?? []) {
      if (choiceIds.has(ch.id)) errs.push(`nœud ${n.id} : identifiant de choix en double « ${ch.id} »`)
      choiceIds.add(ch.id)
      for (const c of Object.keys(ch.competencyScores ?? {})) {
        if (!comps.has(c)) errs.push(`nœud ${n.id}, choix ${ch.id} : score pour compétence inconnue « ${c} »`)
      }
    }
    for (const t of n.transitions ?? []) {
      if (!ids.has(t.nextNodeId)) errs.push(`nœud ${n.id} : transition vers un nœud inexistant « ${t.nextNodeId} »`)
    }
  }

  // Atteignabilité BFS depuis le nœud initial.
  if (ids.has(d.initialNodeId)) {
    const byId = new Map(nodes.map((n) => [n.id, n]))
    const reachable = new Set([d.initialNodeId])
    const queue = [d.initialNodeId]
    let reachesTerminal = false
    while (queue.length) {
      const n = byId.get(queue.shift())
      if (!n) continue
      if (n.terminal) reachesTerminal = true
      for (const t of n.transitions ?? []) {
        if (ids.has(t.nextNodeId) && !reachable.has(t.nextNodeId)) {
          reachable.add(t.nextNodeId)
          queue.push(t.nextNodeId)
        }
      }
    }
    if (!reachesTerminal) errs.push('aucun nœud terminal atteignable depuis le nœud initial')
    for (const n of nodes) if (!reachable.has(n.id)) errs.push(`nœud inatteignable depuis l'initial : « ${n.id} »`)
  }

  return errs
}

/**
 * Contrôles métier d'une épreuve de maîtrise (SF-95), miroir des règles du moteur `evaluation` :
 * poids des compétences = 100, chaque question référence une compétence déclarée, options
 * cohérentes (≥1 correcte ; MULTI autorise plusieurs), couverture compétence × difficulté,
 * et banque assez fournie pour le passTarget visé.
 */
export function validateMasteryGraph(d) {
  const errs = []
  const comps = d.competencies ?? []
  const keys = comps.map((c) => c.key)
  for (const k of dup(keys)) errs.push(`clé de compétence dupliquée : « ${k} »`)
  const sum = comps.reduce((s, c) => s + (c.weight ?? 0), 0)
  if (sum !== 100) errs.push(`la somme des poids de compétences doit valoir 100 (actuel : ${sum})`)
  const keySet = new Set(keys)
  const perComp = new Map(keys.map((k) => [k, new Set()]))
  const questions = d.questions ?? []
  questions.forEach((q, i) => {
    const at = `question #${i}`
    if (!keySet.has(q.competency)) errs.push(`${at} : compétence inconnue « ${q.competency} »`)
    else perComp.get(q.competency).add(q.difficulty)
    const correct = (q.options ?? []).filter((o) => o.correct).length
    if (correct < 1) errs.push(`${at} : aucune option correcte`)
    if (q.type !== 'MULTI' && q.type !== 'ORDERING' && correct > 1) {
      errs.push(`${at} : type ${q.type} mais ${correct} options correctes (une seule attendue)`)
    }
  })
  // Couverture : chaque compétence déclarée doit avoir au moins une question.
  for (const k of keySet) {
    if (!perComp.get(k) || perComp.get(k).size === 0) errs.push(`compétence « ${k} » sans aucune question`)
  }
  // Banque suffisante : au moins autant de questions que l'objectif de maîtrise.
  if (questions.length < (d.passTarget ?? 0)) {
    errs.push(`banque trop petite : ${questions.length} questions pour un passTarget de ${d.passTarget}`)
  }
  // Typo : le tiret cadratin « — » (tic d'IA) est interdit dans tout texte visible.
  const EM = '—'
  const flagged = []
  const scan = (val, where) => { if (typeof val === 'string' && val.includes(EM)) flagged.push(where) }
  scan(d.title, 'title')
  scan(d.objective, 'objective')
  comps.forEach((c, i) => scan(c.label, `competencies[${i}].label`))
  questions.forEach((q, i) => {
    scan(q.prompt, `question #${i}.prompt`)
    scan(q.justification, `question #${i}.justification`)
    scan(q.remediation, `question #${i}.remediation`)
    scan(q.subtheme, `question #${i}.subtheme`)
    ;(q.options ?? []).forEach((o, j) => scan(o.label, `question #${i}.options[${j}].label`))
  })
  if (flagged.length) {
    const sample = flagged.slice(0, 5).join(', ')
    errs.push(`tiret cadratin « — » interdit (${flagged.length} occurrence(s)) : ${sample}${flagged.length > 5 ? '…' : ''}`)
  }
  return errs
}

/** Charge les documents d'un parcours (sans valider). Lève sur JSON invalide. */
export function loadParcoursDocs(dir) {
  const roadmap = readJson(join(dir, 'roadmap.json'))
  const contents = listJson(join(dir, 'nodes')).map((file) => ({ file, data: readJson(file) }))
  const quizzes = listJson(join(dir, 'quizzes')).map((file) => ({ file, data: readJson(file) }))
  const challenges = listJson(join(dir, 'challenges')).map((file) => ({ file, data: readJson(file) }))
  const finalChallenges = listJson(join(dir, 'final-challenge')).map((file) => ({ file, data: readJson(file) }))
  const masteryTests = listJson(join(dir, 'mastery')).map((file) => ({ file, data: readJson(file) }))
  const exams = listJson(join(dir, 'exams')).map((file) => ({ file, data: readJson(file) }))
  const practicals = listJson(join(dir, 'practical')).map((file) => ({ file, data: readJson(file) }))
  return { slug: basename(dir), roadmap, contents, quizzes, challenges, finalChallenges, masteryTests, exams, practicals }
}

/** Valide un parcours (structure ajv + cohérence inter-fichiers). Renvoie la liste d'erreurs. */
export function validateParcoursDir(dir) {
  const errors = []
  const fail = (file, msg) => errors.push(`${file}: ${msg}`)
  const readOr = (file) => {
    try {
      return readJson(file)
    } catch (e) {
      fail(file, `JSON invalide — ${e.message}`)
      return null
    }
  }
  const structural = (file, data, validator) => {
    if (validator(data)) return true
    for (const e of validator.errors) fail(file, `${e.instancePath || '/'} ${e.message}`)
    return false
  }

  const roadmapFile = join(dir, 'roadmap.json')
  if (!existsSync(roadmapFile)) {
    fail(dir, 'roadmap.json manquant')
    return errors
  }
  const roadmap = readOr(roadmapFile)
  if (!roadmap) return errors
  structural(roadmapFile, roadmap, validators.roadmap)

  const nodeSlugs = new Set((roadmap.nodes ?? []).map((n) => n.slug))
  const phaseTitles = new Set((roadmap.phases ?? []).map((p) => p.title))
  const domainNames = new Set((roadmap.certification?.domains ?? []).map((d) => d.name))

  for (const s of dup((roadmap.nodes ?? []).map((n) => n.slug))) fail(roadmapFile, `slug de nœud dupliqué : ${s}`)
  for (const t of dup((roadmap.phases ?? []).map((p) => p.title))) fail(roadmapFile, `titre de phase dupliqué : ${t}`)
  for (const n of roadmap.nodes ?? []) {
    if (n.phase && !phaseTitles.has(n.phase)) fail(roadmapFile, `nœud ${n.slug} : phase inconnue « ${n.phase} »`)
    for (const ed of n.examDomains ?? []) {
      if (!domainNames.has(ed.domain)) fail(roadmapFile, `nœud ${n.slug} : domaine d'examen inconnu « ${ed.domain} »`)
    }
  }
  for (const e of roadmap.edges ?? []) {
    if (!nodeSlugs.has(e.source)) fail(roadmapFile, `arête : source inconnue « ${e.source} »`)
    if (!nodeSlugs.has(e.target)) fail(roadmapFile, `arête : cible inconnue « ${e.target} »`)
    if (e.source === e.target) fail(roadmapFile, `arête : source == cible (${e.source})`)
  }
  const isCert = roadmap.kind === 'CERTIFICATION'
  if (isCert && !roadmap.certification) fail(roadmapFile, 'kind=CERTIFICATION mais bloc certification absent')
  if (!isCert && roadmap.certification) fail(roadmapFile, 'bloc certification présent mais kind ≠ CERTIFICATION')

  const quizByRef = new Map()
  for (const file of listJson(join(dir, 'quizzes'))) {
    const quiz = readOr(file)
    if (!quiz || !structural(file, quiz, validators.quiz)) continue
    if (quizByRef.has(quiz.ref)) fail(file, `ref de quiz dupliquée : ${quiz.ref}`)
    quizByRef.set(quiz.ref, quiz)
    if (!nodeSlugs.has(quiz.node)) fail(file, `nœud inconnu « ${quiz.node} »`)
    for (const q of quiz.questions ?? []) {
      if (!(q.options ?? []).some((o) => o.correct === true)) {
        fail(file, `question « ${q.prompt.slice(0, 40)}… » : aucune option correcte`)
      }
    }
  }

  const contentNodes = []
  for (const file of listJson(join(dir, 'nodes'))) {
    const content = readOr(file)
    if (!content || !structural(file, content, validators.nodeContent)) continue
    contentNodes.push(content.node)
    if (!nodeSlugs.has(content.node)) fail(file, `nœud inconnu « ${content.node} »`)
    for (const s of dup((content.lessons ?? []).map((l) => l.slug))) fail(file, `slug de leçon dupliqué : ${s}`)
    for (const lesson of content.lessons ?? []) {
      for (const p of dup((lesson.sections ?? []).map((sec) => sec.position))) {
        fail(file, `leçon ${lesson.slug} : position de section dupliquée : ${p}`)
      }
      for (const sec of lesson.sections ?? []) {
        if (sec.type === 'QUIZ') {
          if (!sec.quizRef) fail(file, `leçon ${lesson.slug} : section QUIZ sans quizRef`)
          else if (!quizByRef.has(sec.quizRef)) fail(file, `leçon ${lesson.slug} : quizRef inconnu « ${sec.quizRef} »`)
        }
        if (sec.type === 'CODE' && !sec.codeLanguage) {
          fail(file, `leçon ${lesson.slug} : section CODE sans codeLanguage`)
        }
      }
    }
  }
  for (const n of dup(contentNodes)) fail(dir, `plusieurs fichiers de contenu pour le nœud « ${n} »`)

  for (const file of listJson(join(dir, 'challenges'))) {
    const challenge = readOr(file)
    if (!challenge || !structural(file, challenge, validators.challenge)) continue
    if (!nodeSlugs.has(challenge.node)) fail(file, `nœud inconnu « ${challenge.node} »`)
  }

  // Final Challenges (exercices de fin de nœud). Miroir des règles dures du backend
  // (ScenarioValidator) pour un retour immédiat avant l'import : slug connu, un seul par nœud,
  // clés uniques, poids = 100, seuils, graphe atteignable avec terminal.
  const fcNodes = []
  const fcKeys = []
  for (const file of listJson(join(dir, 'final-challenge'))) {
    const fc = readOr(file)
    if (!fc || !structural(file, fc, validators.finalChallenge)) continue
    fcNodes.push(fc.nodeSlug)
    fcKeys.push(fc.scenarioKey)
    if (!nodeSlugs.has(fc.nodeSlug)) fail(file, `nœud inconnu « ${fc.nodeSlug} »`)
    for (const msg of validateFinalChallengeGraph(fc)) fail(file, msg)
  }
  for (const n of dup(fcNodes)) fail(dir, `plusieurs Final Challenges pour le nœud « ${n} »`)
  for (const k of dup(fcKeys)) fail(dir, `scenarioKey de Final Challenge dupliquée : « ${k} »`)

  const masteryNodes = []
  const masteryRefs = []
  for (const file of listJson(join(dir, 'mastery'))) {
    const mt = readOr(file)
    if (!mt || !structural(file, mt, validators.mastery)) continue
    masteryNodes.push(mt.node)
    masteryRefs.push(mt.ref)
    if (!nodeSlugs.has(mt.node)) fail(file, `nœud inconnu « ${mt.node} »`)
    for (const msg of validateMasteryGraph(mt)) fail(file, msg)
  }
  for (const n of dup(masteryNodes)) fail(dir, `plusieurs épreuves de maîtrise pour le nœud « ${n} »`)
  for (const r of dup(masteryRefs)) fail(dir, `ref d'épreuve de maîtrise dupliquée : « ${r} »`)

  for (const file of listJson(join(dir, 'exams'))) {
    const exam = readOr(file)
    if (!exam || !structural(file, exam, validators.exam)) continue
    if (!isCert) fail(file, 'examen présent mais le parcours n’est pas une CERTIFICATION')
    for (const p of dup((exam.items ?? []).map((it) => it.position))) fail(file, `position d'item dupliquée : ${p}`)
    for (const it of exam.items ?? []) {
      if (!domainNames.has(it.domain)) fail(file, `item : domaine inconnu « ${it.domain} »`)
      if (it.kind === 'MCQ') {
        if (!it.quizRef || it.questionIndex == null) fail(file, 'item MCQ : quizRef + questionIndex requis')
        else {
          const quiz = quizByRef.get(it.quizRef)
          if (!quiz) fail(file, `item MCQ : quizRef inconnu « ${it.quizRef} »`)
          else if (it.questionIndex >= (quiz.questions?.length ?? 0)) {
            fail(file, `item MCQ : questionIndex ${it.questionIndex} hors bornes (quiz ${it.quizRef})`)
          }
        }
      }
      if (it.kind === 'TASK' && (!it.prompt || !it.taskSolution)) {
        fail(file, 'item TASK : prompt + taskSolution requis')
      }
    }
  }

  const practicalNodes = []
  for (const file of listJson(join(dir, 'practical'))) {
    const practical = readOr(file)
    if (!practical || !structural(file, practical, validators.practical)) continue
    practicalNodes.push(practical.node)
    if (!nodeSlugs.has(practical.node)) fail(file, `nœud inconnu « ${practical.node} »`)
  }
  for (const n of dup(practicalNodes)) fail(dir, `plusieurs épreuves pratiques pour le nœud « ${n} »`)

  return errors
}
