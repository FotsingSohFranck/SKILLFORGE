-- =============================================================================
-- V21 — Carnet de notes personnel (SF-96)
-- =============================================================================
-- Notes de l'apprenant, rattachées à un NŒUD ou à une LEÇON. Le serveur fait foi.
-- roadmap_id / node_id sont DÉNORMALISÉS (réfs souples) pour classer l'index
-- « Mes notes » par parcours puis par nœud sans jointure inter-contexte.
-- Une seule note par (utilisateur, cible) ; pour une note de nœud, node_id = target_id.
-- =============================================================================

CREATE TABLE notes (
    id          uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id     uuid NOT NULL,                -- réf souple -> iam.users
    target_type varchar(20) NOT NULL,
    target_id   uuid NOT NULL,                -- node_id OU lesson_id selon target_type
    roadmap_id  uuid NOT NULL,                -- réf souple -> catalogue.roadmaps (classement)
    node_id     uuid NOT NULL,                -- réf souple -> catalogue.nodes (classement)
    body        text NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    UNIQUE (user_id, target_type, target_id),
    CONSTRAINT chk_notes_target CHECK (target_type IN ('NODE', 'LESSON'))
);

-- Liste de toutes les notes d'un utilisateur, déjà ordonnée pour l'index parcours -> nœud.
CREATE INDEX idx_notes_user ON notes(user_id, roadmap_id, node_id);

CREATE TRIGGER trg_notes_updated BEFORE UPDATE ON notes
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
