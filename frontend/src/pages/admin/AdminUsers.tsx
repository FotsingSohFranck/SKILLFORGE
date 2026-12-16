import { useEffect, useMemo, useState } from 'react'
import { Card } from '../../components/Card'
import { Button } from '../../components/Button'
import { useToasts } from '../../components/toast/toastStore'
import { useAuth } from '../../auth/authStore'
import {
  ALL_ROLES,
  changeUserRoles,
  listUsers,
  resetProgression,
  setUserEnabled,
  type AdminUser,
  type Role,
} from '../../api/admin'
import { ApiError } from '../../api/types'
import styles from './AdminUsers.module.css'

const ROLE_LABEL: Record<string, string> = {
  LEARNER: 'Apprenant',
  INSTRUCTOR: 'Instructeur',
  ADMIN: 'Admin',
}

/** Éditeur de rôles en ligne pour un utilisateur. Applique les garde-fous « dernier admin ». */
function RoleEditor({
  user,
  isSelf,
  isLastAdmin,
  onSaved,
  onCancel,
}: {
  user: AdminUser
  isSelf: boolean
  isLastAdmin: boolean
  onSaved: (updated: AdminUser) => void
  onCancel: () => void
}) {
  const toasts = useToasts()
  const [roles, setRoles] = useState<string[]>(user.roles)
  const [saving, setSaving] = useState(false)

  // Retirer ADMIN est interdit si l'utilisateur est le dernier admin ou s'il s'agit de soi-même
  // (anti auto-rétrogradation). Le back ne garde pas encore cet invariant (cf. BACKLOG SF-97c).
  const adminLocked = user.roles.includes('ADMIN') && (isSelf || isLastAdmin)

  function toggle(role: Role) {
    if (role === 'ADMIN' && adminLocked && roles.includes('ADMIN')) return
    setRoles((prev) => (prev.includes(role) ? prev.filter((r) => r !== role) : [...prev, role]))
  }

  async function save() {
    setSaving(true)
    try {
      const updated = await changeUserRoles(user.id, roles)
      toasts.push('success', `Rôles mis à jour pour ${updated.displayName}.`)
      onSaved(updated)
    } catch {
      toasts.push('danger', 'Échec de la mise à jour des rôles.')
      setSaving(false)
    }
  }

  const unchanged =
    roles.length === user.roles.length && roles.every((r) => user.roles.includes(r))

  return (
    <div className={styles.editor}>
      <div className={styles.checks}>
        {ALL_ROLES.map((role) => {
          const locked = role === 'ADMIN' && adminLocked && roles.includes('ADMIN')
          return (
            <label key={role} className={styles.check} data-locked={locked}>
              <input
                type="checkbox"
                checked={roles.includes(role)}
                disabled={locked || saving}
                onChange={() => toggle(role)}
              />
              {ROLE_LABEL[role]}
            </label>
          )
        })}
      </div>
      {adminLocked && (
        <p className={styles.hint}>
          {isSelf
            ? 'Vous ne pouvez pas retirer votre propre rôle Admin.'
            : 'Dernier administrateur : son rôle Admin ne peut pas être retiré.'}
        </p>
      )}
      <div className={styles.actions}>
        <Button size="sm" onClick={save} disabled={saving || roles.length === 0 || unchanged}>
          {saving ? 'Enregistrement…' : 'Enregistrer'}
        </Button>
        <Button size="sm" variant="ghost" onClick={onCancel} disabled={saving}>
          Annuler
        </Button>
      </div>
    </div>
  )
}

/** Gestion des utilisateurs (SF-97c) : lister, rechercher/filtrer, modifier les rôles. */
export function AdminUsers() {
  const toasts = useToasts()
  const meId = useAuth((s) => s.user?.id)
  const [users, setUsers] = useState<AdminUser[] | null>(null)
  const [error, setError] = useState(false)
  const [query, setQuery] = useState('')
  const [roleFilter, setRoleFilter] = useState<string>('')
  const [editing, setEditing] = useState<string | null>(null)
  const [toggling, setToggling] = useState<string | null>(null)
  const [confirmReset, setConfirmReset] = useState<string | null>(null)
  const [resetting, setResetting] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    listUsers()
      .then((u) => active && setUsers(u))
      .catch(() => active && setError(true))
    return () => {
      active = false
    }
  }, [])

  // Administrateurs *actifs* : seul ce décompte protège contre le verrouillage de la plateforme.
  const enabledAdminCount = useMemo(
    () => (users ?? []).filter((u) => u.enabled && u.roles.includes('ADMIN')).length,
    [users],
  )

  async function doReset(user: AdminUser) {
    setResetting(user.id)
    try {
      await resetProgression(user.id)
      toasts.push('success', `Progression de ${user.displayName} réinitialisée.`)
      setConfirmReset(null)
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : 'Réinitialisation impossible.')
    } finally {
      setResetting(null)
    }
  }

  async function toggleEnabled(user: AdminUser) {
    setToggling(user.id)
    try {
      const updated = await setUserEnabled(user.id, !user.enabled)
      setUsers((prev) => (prev ?? []).map((u) => (u.id === updated.id ? updated : u)))
      toasts.push('success', updated.enabled ? `${updated.displayName} activé.` : `${updated.displayName} désactivé.`)
    } catch (err) {
      toasts.push('danger', err instanceof ApiError ? err.message : 'Action impossible.')
    } finally {
      setToggling(null)
    }
  }

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    return (users ?? []).filter((u) => {
      const matchesText =
        !q || u.email.toLowerCase().includes(q) || u.displayName.toLowerCase().includes(q)
      const matchesRole = !roleFilter || u.roles.includes(roleFilter)
      return matchesText && matchesRole
    })
  }, [users, query, roleFilter])

  function applyUpdate(updated: AdminUser) {
    setUsers((prev) => (prev ?? []).map((u) => (u.id === updated.id ? updated : u)))
    setEditing(null)
  }

  if (error) {
    return (
      <Card title="Utilisateurs">
        <p className={styles.error}>Impossible de charger les utilisateurs.</p>
      </Card>
    )
  }

  return (
    <div>
      <div className={styles.toolbar}>
        <input
          className={styles.search}
          type="search"
          placeholder="Rechercher par e-mail ou nom…"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          aria-label="Rechercher un utilisateur"
        />
        <select
          className={styles.filter}
          value={roleFilter}
          onChange={(e) => setRoleFilter(e.target.value)}
          aria-label="Filtrer par rôle"
        >
          <option value="">Tous les rôles</option>
          {ALL_ROLES.map((r) => (
            <option key={r} value={r}>
              {ROLE_LABEL[r]}
            </option>
          ))}
        </select>
      </div>

      {users === null ? (
        <p className={styles.muted}>Chargement…</p>
      ) : (
        <>
          <p className={styles.count}>
            {filtered.length} utilisateur{filtered.length > 1 ? 's' : ''}
            {filtered.length !== users.length ? ` sur ${users.length}` : ''}
          </p>
          <ul className={styles.list}>
            {filtered.map((u) => {
              const isSelf = u.id === meId
              const isLastAdmin = u.enabled && u.roles.includes('ADMIN') && enabledAdminCount <= 1
              // Désactivation interdite sur soi-même et sur le dernier admin actif (miroir du back).
              const disableBlocked = u.enabled && (isSelf || isLastAdmin)
              return (
                <li key={u.id} className={styles.row}>
                  <div className={styles.identity}>
                    <span className={styles.name}>
                      {u.displayName}
                      {isSelf && <span className={styles.selfTag}>vous</span>}
                    </span>
                    <span className={styles.email}>{u.email}</span>
                  </div>
                  <div className={styles.rolesCell}>
                    {u.roles.map((r) => (
                      <span key={r} className={styles.badge} data-role={r}>
                        {ROLE_LABEL[r] ?? r}
                      </span>
                    ))}
                  </div>
                  <span className={styles.status} data-enabled={u.enabled}>
                    {u.enabled ? 'Actif' : 'Désactivé'}
                  </span>
                  <div className={styles.rowAction}>
                    {editing === u.id ? (
                      <RoleEditor
                        user={u}
                        isSelf={isSelf}
                        isLastAdmin={isLastAdmin}
                        onSaved={applyUpdate}
                        onCancel={() => setEditing(null)}
                      />
                    ) : confirmReset === u.id ? (
                      <div className={styles.confirm}>
                        <span className={styles.confirmText}>
                          Effacer toute la progression de <strong>{u.displayName}</strong> ? Cette
                          action est irréversible.
                        </span>
                        <div className={styles.actions}>
                          <Button
                            size="sm"
                            variant="danger"
                            onClick={() => doReset(u)}
                            disabled={resetting !== null}
                          >
                            {resetting === u.id ? 'Réinitialisation…' : 'Oui, réinitialiser'}
                          </Button>
                          <Button
                            size="sm"
                            variant="ghost"
                            onClick={() => setConfirmReset(null)}
                            disabled={resetting !== null}
                          >
                            Annuler
                          </Button>
                        </div>
                      </div>
                    ) : (
                      <>
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={() => setEditing(u.id)}
                          disabled={editing !== null || toggling !== null}
                        >
                          Modifier les rôles
                        </Button>
                        <Button
                          size="sm"
                          variant={u.enabled ? 'danger' : 'primary'}
                          onClick={() => toggleEnabled(u)}
                          disabled={toggling !== null || editing !== null || disableBlocked}
                          title={
                            disableBlocked
                              ? isSelf
                                ? 'Vous ne pouvez pas désactiver votre propre compte.'
                                : 'Impossible de désactiver le dernier administrateur actif.'
                              : undefined
                          }
                        >
                          {u.enabled ? 'Désactiver' : 'Activer'}
                        </Button>
                        <Button
                          size="sm"
                          variant="ghost"
                          onClick={() => setConfirmReset(u.id)}
                          disabled={editing !== null || toggling !== null}
                        >
                          Réinitialiser
                        </Button>
                      </>
                    )}
                  </div>
                </li>
              )
            })}
            {filtered.length === 0 && (
              <li className={styles.muted}>Aucun utilisateur ne correspond.</li>
            )}
          </ul>
        </>
      )}
    </div>
  )
}
