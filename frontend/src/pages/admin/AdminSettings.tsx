import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import { Button } from '../../components/Button'
import { Input } from '../../components/Input'
import { useToasts } from '../../components/toast/toastStore'
import {
  getAnnouncement,
  updateAnnouncement,
  getMasteryDefaults,
  updateMasteryDefaults,
  getLevels,
  updateLevel,
  getBadges,
  updateBadge,
  type MasteryDefaults,
  type AdminLevel,
  type AdminBadge,
} from '../../api/admin'
import { ApiError, type Announcement } from '../../api/types'
import styles from './AdminSettings.module.css'

/**
 * Paramètres de la plateforme (SF-101). Trois sections : valeurs par défaut des épreuves de maîtrise
 * (SF-101b), barème XP/niveaux et badges (SF-101a). Lecture/écriture ADMIN.
 */
export function AdminSettings() {
  return (
    <div className={styles.wrap}>
      <AnnouncementSection />
      <MasterySection />
      <LevelsSection />
      <BadgesSection />
    </div>
  )
}

// --- Section 0 : bannière d'annonce de la landing (Lot B) ---

function AnnouncementSection() {
  const toasts = useToasts()
  const [ann, setAnn] = useState<Announcement | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    getAnnouncement()
      .then(setAnn)
      .catch(() => toasts.push('danger', "Impossible de charger la bannière d'annonce."))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const setField = (key: keyof Announcement, value: string | boolean) =>
    setAnn((a) => (a ? { ...a, [key]: value } : a))

  const valid = ann !== null && ann.message.trim().length > 0 && ann.message.length <= 300

  const save = async () => {
    if (!ann || !valid) return
    setSaving(true)
    try {
      setAnn(
        await updateAnnouncement({
          enabled: ann.enabled,
          message: ann.message.trim(),
          linkLabel: ann.linkLabel?.trim() || null,
          linkHref: ann.linkHref?.trim() || null,
        }),
      )
      toasts.push('success', "Bannière d'annonce enregistrée.")
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : "Échec de l'enregistrement.")
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card title="Bannière d'annonce (landing)">
      <p className={styles.intro}>
        Bandeau affiché en haut de la page d'accueil publique. Décoche « Afficher » pour le masquer.
        Le lien est optionnel (laisser vide pour un simple message).
      </p>
      {ann === null ? (
        <p className={styles.muted}>Chargement…</p>
      ) : (
        <>
          <label className={styles.checkRow}>
            <input
              type="checkbox"
              checked={ann.enabled}
              onChange={(e) => setField('enabled', e.target.checked)}
            />
            <span>Afficher la bannière</span>
          </label>
          <div className={styles.grid}>
            <Input
              label="Message"
              value={ann.message}
              maxLength={300}
              onChange={(e) => setField('message', e.target.value)}
            />
            <Input
              label="Libellé du lien (optionnel)"
              value={ann.linkLabel ?? ''}
              maxLength={80}
              onChange={(e) => setField('linkLabel', e.target.value)}
            />
            <Input
              label="Cible du lien (optionnel : #ancre ou URL)"
              value={ann.linkHref ?? ''}
              maxLength={300}
              onChange={(e) => setField('linkHref', e.target.value)}
            />
          </div>
          <div className={styles.actions}>
            <Button variant="primary" onClick={save} disabled={saving || !valid}>
              {saving ? 'Enregistrement…' : 'Enregistrer'}
            </Button>
          </div>
        </>
      )}
    </Card>
  )
}

// --- Section 1 : défauts maîtrise (SF-101b) ---

function MasterySection() {
  const toasts = useToasts()
  const [mastery, setMastery] = useState<MasteryDefaults | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    getMasteryDefaults()
      .then(setMastery)
      .catch(() => toasts.push('danger', 'Impossible de charger les paramètres de maîtrise.'))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const setField = (key: keyof MasteryDefaults, value: number) =>
    setMastery((m) => (m ? { ...m, [key]: value } : m))

  const valid =
    mastery !== null &&
    mastery.masteryPerCompetency >= 1 &&
    mastery.remediationBurst >= 0 &&
    mastery.maxWrongFactor >= 1

  const save = async () => {
    if (!mastery || !valid) return
    setSaving(true)
    try {
      setMastery(await updateMasteryDefaults(mastery))
      toasts.push('success', 'Paramètres de maîtrise enregistrés.')
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : "Échec de l'enregistrement.")
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card title="Épreuves de maîtrise — valeurs par défaut">
      <p className={styles.intro}>
        Appliquées à l'<strong>import</strong> d'une épreuve de maîtrise lorsque le bundle ne les
        précise pas. Les épreuves déjà importées ne sont pas modifiées.
      </p>
      {mastery === null ? (
        <p className={styles.muted}>Chargement…</p>
      ) : (
        <>
          <div className={styles.grid}>
            <Input
              label="Bonnes réponses par compétence et par palier"
              type="number"
              min={1}
              value={mastery.masteryPerCompetency}
              onChange={(e) => setField('masteryPerCompetency', Number(e.target.value))}
            />
            <Input
              label="Questions de renfort après une erreur"
              type="number"
              min={0}
              value={mastery.remediationBurst}
              onChange={(e) => setField('remediationBurst', Number(e.target.value))}
            />
            <Input
              label="Facteur de plafond d'erreurs (× objectif)"
              type="number"
              min={1}
              value={mastery.maxWrongFactor}
              onChange={(e) => setField('maxWrongFactor', Number(e.target.value))}
            />
          </div>
          <p className={styles.hint}>
            Plafond d'erreurs = <code>objectif × facteur</code>. « Renfort » = questions non notées
            réinjectées après une mauvaise réponse.
          </p>
          <div className={styles.actions}>
            <Button variant="primary" onClick={save} disabled={saving || !valid}>
              {saving ? 'Enregistrement…' : 'Enregistrer'}
            </Button>
          </div>
        </>
      )}
    </Card>
  )
}

// --- Section 2 : barème XP / niveaux (SF-101a) ---

function LevelsSection() {
  const toasts = useToasts()
  const [levels, setLevels] = useState<AdminLevel[] | null>(null)
  const [savingCode, setSavingCode] = useState<string | null>(null)

  useEffect(() => {
    getLevels()
      .then(setLevels)
      .catch(() => toasts.push('danger', 'Impossible de charger les niveaux.'))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const patch = (code: string, key: 'name' | 'minXp', value: string | number) =>
    setLevels((ls) => ls?.map((l) => (l.code === code ? { ...l, [key]: value } : l)) ?? null)

  const save = async (lvl: AdminLevel) => {
    if (!lvl.name.trim() || lvl.minXp < 0) {
      toasts.push('danger', 'Libellé requis et seuil XP ≥ 0.')
      return
    }
    setSavingCode(lvl.code)
    try {
      const saved = await updateLevel(lvl.code, lvl.name, lvl.minXp)
      setLevels((ls) => ls?.map((l) => (l.code === saved.code ? saved : l)) ?? null)
      toasts.push('success', `Niveau « ${saved.name} » enregistré.`)
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : "Échec de l'enregistrement.")
    } finally {
      setSavingCode(null)
    }
  }

  return (
    <Card title="Barème XP — niveaux">
      <p className={styles.intro}>
        Seuil d'XP et libellé de chaque palier (du débutant au professionnel). Le code et l'ordre ne
        sont pas modifiables ici.
      </p>
      {levels === null ? (
        <p className={styles.muted}>Chargement…</p>
      ) : (
        <ul className={styles.rows}>
          {levels.map((l) => (
            <li key={l.code} className={styles.row}>
              <code className={styles.code}>{l.code}</code>
              <Input
                label="Libellé"
                value={l.name}
                onChange={(e) => patch(l.code, 'name', e.target.value)}
              />
              <Input
                label="Seuil XP"
                type="number"
                min={0}
                value={l.minXp}
                onChange={(e) => patch(l.code, 'minXp', Number(e.target.value))}
              />
              <Button
                variant="secondary"
                size="sm"
                onClick={() => save(l)}
                disabled={savingCode === l.code}
              >
                {savingCode === l.code ? '…' : 'Enregistrer'}
              </Button>
            </li>
          ))}
        </ul>
      )}
    </Card>
  )
}

// --- Section 3 : badges (SF-101a) ---

function BadgesSection() {
  const toasts = useToasts()
  const [badges, setBadges] = useState<AdminBadge[] | null>(null)
  // Édition locale : libellé + config JSON (texte brut, validé au save).
  const [drafts, setDrafts] = useState<Record<string, { name: string; config: string }>>({})
  const [savingCode, setSavingCode] = useState<string | null>(null)

  useEffect(() => {
    getBadges()
      .then((bs) => {
        setBadges(bs)
        setDrafts(
          Object.fromEntries(
            bs.map((b) => [b.code, { name: b.name, config: JSON.stringify(b.ruleConfig, null, 2) }]),
          ),
        )
      })
      .catch(() => toasts.push('danger', 'Impossible de charger les badges.'))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const patch = (code: string, key: 'name' | 'config', value: string) =>
    setDrafts((d) => ({ ...d, [code]: { ...d[code], [key]: value } }))

  const save = async (b: AdminBadge) => {
    const draft = drafts[b.code]
    if (!draft?.name.trim()) {
      toasts.push('danger', 'Libellé requis.')
      return
    }
    let config: Record<string, unknown>
    try {
      config = draft.config.trim() ? JSON.parse(draft.config) : {}
      if (typeof config !== 'object' || Array.isArray(config)) throw new Error()
    } catch {
      toasts.push('danger', `Config JSON invalide pour « ${b.code} ».`)
      return
    }
    setSavingCode(b.code)
    try {
      const saved = await updateBadge(b.code, draft.name, config)
      setBadges((bs) => bs?.map((x) => (x.code === saved.code ? saved : x)) ?? null)
      toasts.push('success', `Badge « ${saved.name} » enregistré.`)
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : "Échec de l'enregistrement.")
    } finally {
      setSavingCode(null)
    }
  }

  return (
    <Card title="Badges — règles d'obtention">
      <p className={styles.intro}>
        Libellé et <strong>paramètres</strong> de chaque badge (ex. <code>{'{ "xp": 1000 }'}</code> ou{' '}
        <code>{'{ "days": 7 }'}</code>). Le type de règle n'est pas modifiable (lié à la logique
        d'attribution).
      </p>
      {badges === null ? (
        <p className={styles.muted}>Chargement…</p>
      ) : (
        <ul className={styles.rows}>
          {badges.map((b) => (
            <li key={b.code} className={styles.badgeRow}>
              <div className={styles.badgeHead}>
                <code className={styles.code}>{b.code}</code>
                <span className={styles.ruleType}>{b.ruleType}</span>
              </div>
              <Input
                label="Libellé"
                value={drafts[b.code]?.name ?? ''}
                onChange={(e) => patch(b.code, 'name', e.target.value)}
              />
              <label className={styles.jsonField}>
                <span className={styles.jsonLabel}>Paramètres (JSON)</span>
                <textarea
                  className={styles.json}
                  rows={3}
                  spellCheck={false}
                  value={drafts[b.code]?.config ?? ''}
                  onChange={(e) => patch(b.code, 'config', e.target.value)}
                />
              </label>
              <div className={styles.actions}>
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() => save(b)}
                  disabled={savingCode === b.code}
                >
                  {savingCode === b.code ? '…' : 'Enregistrer'}
                </Button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </Card>
  )
}
