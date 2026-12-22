// Génère des variantes WebP responsives pour toutes les images JPG de public/images.
// Idempotent : une variante à jour (plus récente que sa source) est ignorée.
// Lancé automatiquement avant `vite build` (script npm `prebuild`).
//
// IMPORTANT : la liste des largeurs doit rester synchronisée avec `IMAGE_WIDTHS`
// dans src/components/ResponsiveImage.tsx.

import { readdir, stat, mkdir, writeFile } from 'node:fs/promises'
import { existsSync } from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import sharp from 'sharp'

const WIDTHS = [320, 640, 960, 1280]
const QUALITY = 72
const CONCURRENCY = 8

const here = path.dirname(fileURLToPath(import.meta.url))
const PUBLIC_DIR = path.resolve(here, '..', 'public')
const IMAGES_DIR = path.resolve(PUBLIC_DIR, 'images')
// Manifeste de toutes les images remplaçables en admin (Lot C). Consommé par la page admin
// « Images » pour lister les clés et par le résolveur front (image serveur vs image figée).
const MANIFEST_PATH = path.resolve(PUBLIC_DIR, 'images-manifest.json')

/** Liste récursive des fichiers .jpg/.jpeg sous un dossier. */
async function listJpegs(dir) {
  const out = []
  const entries = await readdir(dir, { withFileTypes: true })
  for (const e of entries) {
    const full = path.join(dir, e.name)
    if (e.isDirectory()) {
      out.push(...(await listJpegs(full)))
    } else if (/\.jpe?g$/i.test(e.name)) {
      out.push(full)
    }
  }
  return out
}

/** Liste récursive des images sources (jpg/jpeg/png), hors variantes WebP générées. */
async function listSources(dir) {
  const out = []
  const entries = await readdir(dir, { withFileTypes: true })
  for (const e of entries) {
    const full = path.join(dir, e.name)
    if (e.isDirectory()) {
      out.push(...(await listSources(full)))
    } else if (/\.(jpe?g|png)$/i.test(e.name)) {
      out.push(full)
    }
  }
  return out
}

/** Écrit le manifeste des images : clé (chemin sans extension), src figé, catégorie, libellé. */
async function writeManifest() {
  const sources = await listSources(IMAGES_DIR)
  const entries = sources
    .map((full) => {
      const rel = path.relative(IMAGES_DIR, full).split(path.sep).join('/')
      const key = rel.replace(/\.(jpe?g|png)$/i, '')
      const segments = key.split('/')
      // Fichiers à la racine de /images (ex. hero-home) = visuels de la landing.
      const category = segments.length > 1 ? segments[0] : 'landing'
      return { key, src: `/images/${rel}`, category, label: segments[segments.length - 1] }
    })
    .sort((a, b) => a.key.localeCompare(b.key))
  await writeFile(MANIFEST_PATH, JSON.stringify(entries, null, 0))
  return entries.length
}

const skipped = []

/** Génère les variantes manquantes/obsolètes d'une image. Renvoie le nombre écrit.
 *  Un fichier illisible (format non supporté, corrompu) est ignoré, pas fatal. */
async function processOne(src) {
  const srcStat = await stat(src)
  const base = src.replace(/\.jpe?g$/i, '')
  let written = 0
  let srcWidth
  try {
    const meta = await sharp(src).metadata()
    srcWidth = meta.width ?? Infinity
  } catch {
    skipped.push(path.relative(IMAGES_DIR, src))
    return 0
  }
  for (const w of WIDTHS) {
    const out = `${base}-${w}.webp`
    if (existsSync(out)) {
      const outStat = await stat(out)
      if (outStat.mtimeMs >= srcStat.mtimeMs) continue // à jour
    }
    try {
      // Ne pas agrandir : la variante est plafonnée à la largeur source.
      await sharp(src)
        .resize({ width: Math.min(w, srcWidth), withoutEnlargement: true })
        .webp({ quality: QUALITY })
        .toFile(out)
      written++
    } catch {
      skipped.push(path.relative(IMAGES_DIR, src))
      break
    }
  }
  return written
}

/** Pool de parallélisme simple. */
async function runPool(items, worker, size) {
  let i = 0
  let totalWritten = 0
  const workers = Array.from({ length: Math.min(size, items.length) }, async () => {
    while (i < items.length) {
      const idx = i++
      totalWritten += await worker(items[idx])
    }
  })
  await Promise.all(workers)
  return totalWritten
}

async function main() {
  if (!existsSync(IMAGES_DIR)) {
    console.log(`[optimize-images] dossier absent, rien à faire : ${IMAGES_DIR}`)
    return
  }
  await mkdir(IMAGES_DIR, { recursive: true })
  const files = await listJpegs(IMAGES_DIR)
  const start = Date.now()
  const written = await runPool(files, processOne, CONCURRENCY)
  const secs = ((Date.now() - start) / 1000).toFixed(1)
  const manifestCount = await writeManifest()
  console.log(
    `[optimize-images] ${files.length} sources, ${written} variantes WebP écrites ` +
      `(${WIDTHS.join('/')} px, qualité ${QUALITY}) en ${secs}s ; ` +
      `manifeste : ${manifestCount} image(s) remplaçable(s)`,
  )
  if (skipped.length) {
    const unique = [...new Set(skipped)]
    console.warn(
      `[optimize-images] ${unique.length} fichier(s) ignoré(s) (format non supporté) : ` +
        unique.slice(0, 10).join(', ') + (unique.length > 10 ? ' …' : ''),
    )
  }
}

main().catch((err) => {
  console.error('[optimize-images] échec :', err)
  process.exit(1)
})
