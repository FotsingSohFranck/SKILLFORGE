import { useEffect, useMemo, useRef, useState } from 'react'
import { Card } from '../../components/Card'
import { Button } from '../../components/Button'
import { Input } from '../../components/Input'
import { useToasts } from '../../components/toast/toastStore'
import {
  listMediaOverrides,
  uploadMediaImage,
  deleteMediaImage,
  type MediaOverrideInfo,
} from '../../api/admin'
import { ApiError } from '../../api/types'
import { useMediaOverrides } from '../../media/mediaOverrides'
import styles from './AdminImages.module.css'

/** Entrée du manifeste généré au build (`public/images-manifest.json`). */
interface ManifestEntry {
  key: string
  src: string
  category: string
  label: string
}

const CATEGORY_LABELS: Record<string, string> = {
  landing: 'Landing',
  tracks: 'Parcours',
  lessons: 'Leçons',
}
/** Plafond d'affichage (le catalogue leçons est volumineux) : on invite à filtrer au-delà. */
const MAX_RENDER = 60

/**
 * Console des images configurables (Lot C — C2). Liste toutes les images remplaçables (manifeste),
 * indique celles déjà remplacées, et permet d'uploader un remplacement (converti en WebP côté
 * serveur) ou de réinitialiser vers l'image figée. Recherche + filtre par catégorie.
 */
export function AdminImages() {
  const toasts = useToasts()
  const reloadGlobal = useMediaOverrides((s) => s.load)
  const [manifest, setManifest] = useState<ManifestEntry[] | null>(null)
  const [overrides, setOverrides] = useState<Record<string, MediaOverrideInfo>>({})
  const [search, setSearch] = useState('')
  const [category, setCategory] = useState('all')
  const [busyKey, setBusyKey] = useState<string | null>(null)

  useEffect(() => {
    fetch('/images-manifest.json')
      .then((r) => (r.ok ? (r.json() as Promise<ManifestEntry[]>) : []))
      .then(setManifest)
      .catch(() => setManifest([]))
    listMediaOverrides()
      .then((list) => setOverrides(Object.fromEntries(list.map((o) => [o.imageKey, o]))))
      .catch(() => toasts.push('danger', 'Impossible de charger les images remplacées.'))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const categories = useMemo(() => {
    const set = new Set((manifest ?? []).map((m) => m.category))
    return ['all', ...[...set].sort()]
  }, [manifest])

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    return (manifest ?? []).filter(
      (m) =>
        (category === 'all' || m.category === category) &&
        (q === '' || m.key.toLowerCase().includes(q) || m.label.toLowerCase().includes(q)),
    )
  }, [manifest, search, category])

  const shown = filtered.slice(0, MAX_RENDER)
  const overriddenCount = Object.keys(overrides).length

  async function onUpload(key: string, file: File | undefined) {
    if (!file) return
    setBusyKey(key)
    try {
      const info = await uploadMediaImage(key, file)
      setOverrides((prev) => ({ ...prev, [key]: info }))
      await reloadGlobal()
      toasts.push('success', `Image « ${key} » remplacée.`)
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : "Échec de l'envoi.")
    } finally {
      setBusyKey(null)
    }
  }

  async function onReset(key: string) {
    setBusyKey(key)
    try {
      await deleteMediaImage(key)
      setOverrides((prev) => {
        const next = { ...prev }
        delete next[key]
        return next
      })
      await reloadGlobal()
      toasts.push('success', `Image « ${key} » réinitialisée.`)
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : 'Échec de la réinitialisation.')
    } finally {
      setBusyKey(null)
    }
  }

  return (
    <Card title="Images de la plateforme">
      <p className={styles.intro}>
        Remplace n'importe quelle image (landing, couvertures de parcours, illustrations de leçons)
        par ton propre visuel. Il est converti en <strong>WebP responsive</strong> côté serveur et
        s'affiche partout aussitôt. « Réinitialiser » restaure l'image d'origine.
      </p>

      <div className={styles.controls}>
        <Input
          label="Rechercher"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="docker, hero, mon-slug…"
        />
        <label className={styles.catField}>
          <span className={styles.catLabel}>Catégorie</span>
          <select
            className={styles.select}
            value={category}
            onChange={(e) => setCategory(e.target.value)}
          >
            {categories.map((c) => (
              <option key={c} value={c}>
                {c === 'all' ? 'Toutes' : (CATEGORY_LABELS[c] ?? c)}
              </option>
            ))}
          </select>
        </label>
      </div>

      <p className={styles.count}>
        {filtered.length} image(s) · {overriddenCount} remplacée(s)
        {filtered.length > shown.length ? ` · affichage des ${shown.length} premières, affine la recherche` : ''}
      </p>

      {manifest === null ? (
        <p className={styles.muted}>Chargement…</p>
      ) : shown.length === 0 ? (
        <p className={styles.muted}>Aucune image ne correspond.</p>
      ) : (
        <ul className={styles.grid}>
          {shown.map((m) => (
            <ImageCard
              key={m.key}
              entry={m}
              override={overrides[m.key]}
              busy={busyKey === m.key}
              onUpload={onUpload}
              onReset={onReset}
            />
          ))}
        </ul>
      )}
    </Card>
  )
}

interface ImageCardProps {
  entry: ManifestEntry
  override?: MediaOverrideInfo
  busy: boolean
  onUpload: (key: string, file: File | undefined) => void
  onReset: (key: string) => void
}

function ImageCard({ entry, override, busy, onUpload, onReset }: ImageCardProps) {
  const fileRef = useRef<HTMLInputElement>(null)
  const [broken, setBroken] = useState(false)
  // Si remplacée : aperçu serveur (640 px) avec anti-cache ; sinon l'image figée.
  const preview = override
    ? `/api/v1/media/640/${entry.key}?v=${encodeURIComponent(override.updatedAt)}`
    : entry.src

  return (
    <li className={styles.item}>
      <div className={styles.thumb}>
        {broken ? (
          <span className={styles.brokenMsg}>aperçu indisponible</span>
        ) : (
          <img src={preview} alt={entry.label} loading="lazy" decoding="async" onError={() => setBroken(true)} />
        )}
        {override && <span className={styles.badge}>Remplacée</span>}
      </div>
      <code className={styles.key} title={entry.key}>
        {entry.key}
      </code>
      <div className={styles.actions}>
        <input
          ref={fileRef}
          type="file"
          accept="image/*"
          hidden
          onChange={(e) => {
            onUpload(entry.key, e.target.files?.[0])
            e.target.value = ''
          }}
        />
        <Button variant="secondary" size="sm" disabled={busy} onClick={() => fileRef.current?.click()}>
          {busy ? '…' : 'Remplacer'}
        </Button>
        {override && (
          <Button variant="ghost" size="sm" disabled={busy} onClick={() => onReset(entry.key)}>
            Réinitialiser
          </Button>
        )}
      </div>
    </li>
  )
}
