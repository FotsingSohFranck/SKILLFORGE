-- =============================================================================
-- V26 — Bannière d'annonce de la landing (configurable en admin). Table singleton (id = 1).
-- =============================================================================

CREATE TABLE platform_announcement (
    id         smallint     PRIMARY KEY DEFAULT 1,
    enabled    boolean      NOT NULL DEFAULT true,
    message    varchar(300) NOT NULL,
    link_label varchar(80),
    link_href  varchar(300),
    updated_at timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT chk_announcement_singleton CHECK (id = 1)
);

-- Valeur initiale = le texte historiquement codé en dur dans la landing.
INSERT INTO platform_announcement (id, enabled, message, link_label, link_href) VALUES
    (1, true,
     '✦ Nouveau — les épreuves de maîtrise adaptatives sont disponibles sur tous les parcours.',
     'Découvrir', '#parcours');
