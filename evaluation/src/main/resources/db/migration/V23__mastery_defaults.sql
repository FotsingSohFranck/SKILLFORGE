-- SF-101b : paramètres par défaut des épreuves de maîtrise, modifiables par un admin.
-- Table singleton (une seule ligne, id = 1) : appliquée à l'ingestion quand le document pivot
-- ne précise pas ces valeurs. max_wrong_factor : maxWrong = passTarget * facteur.
CREATE TABLE mastery_defaults (
    id                     SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    mastery_per_competency INT NOT NULL DEFAULT 3 CHECK (mastery_per_competency > 0),
    remediation_burst      INT NOT NULL DEFAULT 2 CHECK (remediation_burst >= 0),
    max_wrong_factor       INT NOT NULL DEFAULT 3 CHECK (max_wrong_factor > 0),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Ligne unique initiale avec les valeurs historiques (équivalent des constantes codées en dur).
INSERT INTO mastery_defaults (id) VALUES (1);
