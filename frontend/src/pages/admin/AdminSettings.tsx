import { useEffect, useState } from 'react'
import { Card } from '../../components/Card'
import { Button } from '../../components/Button'
import { Input } from '../../components/Input'
import { useToasts } from '../../components/toast/toastStore'
import { getMasteryDefaults, updateMasteryDefaults, type MasteryDefaults } from '../../api/admin'
import { ApiError } from '../../api/types'
import styles from './AdminSettings.module.css'

/**
 * Paramètres de la plateforme (SF-101). Section 1 : valeurs par défaut des épreuves de maîtrise
 * (SF-101b) appliquées à l'import quand le pivot ne les précise pas. Lecture/écriture ADMIN.
 */
export function AdminSettings() {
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
      const saved = await updateMasteryDefaults(mastery)
      setMastery(saved)
      toasts.push('success', 'Paramètres de maîtrise enregistrés.')
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : "Échec de l'enregistrement.")
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className={styles.wrap}>
      <Card title="Épreuves de maîtrise — valeurs par défaut">
        <p className={styles.intro}>
          Ces valeurs sont appliquées à l'<strong>import</strong> d'une épreuve de maîtrise lorsque le
          bundle ne les précise pas. Les épreuves déjà importées ne sont pas modifiées.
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
    </div>
  )
}
