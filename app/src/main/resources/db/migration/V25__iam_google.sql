-- =============================================================================
-- V23 — Connexion Google (OpenID Connect)
-- Les comptes créés via Google n'ont pas de mot de passe local : password_hash
-- devient nullable. On stocke le `sub` Google (identifiant stable du compte) pour
-- retrouver/relier l'utilisateur lors des connexions suivantes.
-- =============================================================================

ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

ALTER TABLE users ADD COLUMN google_sub varchar(255) UNIQUE;
