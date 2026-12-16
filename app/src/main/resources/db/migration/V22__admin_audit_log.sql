-- SF-101 : journal d'audit des actions d'administration.
--
-- Capture générique (via WebFilter) de toute requête mutante (POST/PUT/PATCH/DELETE) sur
-- /api/v1/admin/**, une fois la réponse émise : qui (actor_id = sujet JWT), quoi (méthode + chemin)
-- et résultat (status HTTP). L'email/nom de l'acteur n'est pas dupliqué ici : il est résolu par
-- jointure sur users à la lecture. Table en append-only (aucune mise à jour).

CREATE TABLE admin_audit_log (
    id         uuid PRIMARY KEY DEFAULT uuidv7(),
    actor_id   uuid,
    method     text NOT NULL,
    path       text NOT NULL,
    status     int  NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_admin_audit_log_created_at ON admin_audit_log (created_at DESC);
CREATE INDEX idx_admin_audit_log_actor ON admin_audit_log (actor_id);
