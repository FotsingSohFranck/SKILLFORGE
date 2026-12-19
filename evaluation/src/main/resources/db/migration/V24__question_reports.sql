-- SF-101c : signalements d'apprenants « question erronée » + file de modération admin.
-- Référence dure vers la question (intra-contexte evaluation) ; références souples vers iam.users
-- (reporter_id / resolver_id). Statut OPEN -> RESOLVED | DISMISSED.
CREATE TABLE question_reports (
    id          uuid PRIMARY KEY DEFAULT uuidv7(),
    question_id uuid NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    reporter_id uuid NOT NULL,                 -- réf souple -> iam.users
    reason      text NOT NULL,
    status      varchar(20) NOT NULL DEFAULT 'OPEN',
    created_at  timestamptz NOT NULL DEFAULT now(),
    resolved_at timestamptz,
    resolver_id uuid,                          -- réf souple -> iam.users (admin ayant traité)
    CONSTRAINT chk_question_reports_status CHECK (status IN ('OPEN', 'RESOLVED', 'DISMISSED'))
);

CREATE INDEX idx_question_reports_status   ON question_reports(status, created_at DESC);
CREATE INDEX idx_question_reports_question ON question_reports(question_id);
