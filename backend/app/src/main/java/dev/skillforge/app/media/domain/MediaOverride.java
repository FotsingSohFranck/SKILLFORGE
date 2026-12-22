package dev.skillforge.app.media.domain;

import java.time.Instant;

/** Métadonnées d'une image remplacée par l'admin (le contenu binaire vit sur le volume de médias). */
public record MediaOverride(String imageKey, int width, int height, Instant updatedAt) {
}
