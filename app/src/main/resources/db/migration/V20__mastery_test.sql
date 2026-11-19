-- SF-95 : épreuve de maîtrise adaptative par nœud.
--
-- Choix de stockage : la banque (compétences + questions + options + réglages) est stockée telle
-- quelle en jsonb (payload = record MasteryTest sérialisé). La banque est lue en entier au démarrage
-- d'une tentative puis exploitée en mémoire par le moteur ; on n'a pas besoin de la requêter au grain
-- question en SQL. Une épreuve par nœud (node_id unique).
--
-- La tentative ne persiste PAS l'état interne du moteur : elle persiste le JOURNAL des réponses
-- (events jsonb = liste ordonnée de {questionIndex, remediation, correct}). Le moteur étant
-- déterministe, rejouer le journal reconstruit exactement l'état — pas de duplication d'état fragile.

CREATE TABLE mastery_tests (
    id          uuid PRIMARY KEY DEFAULT uuidv7(),
    node_id     uuid NOT NULL UNIQUE,
    ref         text,
    title       text NOT NULL,
    payload     jsonb NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE mastery_attempts (
    id           uuid PRIMARY KEY DEFAULT uuidv7(),
    test_id      uuid NOT NULL REFERENCES mastery_tests(id) ON DELETE CASCADE,
    learner_id   uuid NOT NULL,
    status       text NOT NULL DEFAULT 'IN_PROGRESS',
    events       jsonb NOT NULL DEFAULT '[]'::jsonb,
    started_at   timestamptz NOT NULL DEFAULT now(),
    finished_at  timestamptz
);

CREATE INDEX idx_mastery_attempts_learner ON mastery_attempts(learner_id);
CREATE INDEX idx_mastery_attempts_test ON mastery_attempts(test_id);
