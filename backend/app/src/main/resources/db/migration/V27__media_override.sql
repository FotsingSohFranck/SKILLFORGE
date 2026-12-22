-- =============================================================================
-- V27 — Registre des images remplacées par l'admin (Lot C). Le binaire (variantes WebP)
-- vit sur le volume de médias ; cette table ne porte que les métadonnées.
-- =============================================================================

CREATE TABLE media_override (
    image_key  varchar(200) PRIMARY KEY,
    width      integer      NOT NULL,
    height     integer      NOT NULL,
    updated_at timestamptz  NOT NULL DEFAULT now()
);
