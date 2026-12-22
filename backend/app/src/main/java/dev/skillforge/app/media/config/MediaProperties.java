package dev.skillforge.app.media.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Configuration des images configurables (Lot C) : racine du volume de médias, largeurs des
 * variantes WebP, qualité (1–100) et taille max d'upload (octets). Valeurs par défaut sûres.
 */
@ConfigurationProperties(prefix = "skillforge.media")
public record MediaProperties(String root, List<Integer> widths, int quality, long maxUploadBytes) {

    public MediaProperties {
        if (root == null || root.isBlank()) {
            root = "./media";
        }
        if (widths == null || widths.isEmpty()) {
            widths = List.of(320, 640, 960, 1280);
        }
        if (quality <= 0 || quality > 100) {
            quality = 72;
        }
        if (maxUploadBytes <= 0) {
            maxUploadBytes = 8L * 1024 * 1024;
        }
    }
}
