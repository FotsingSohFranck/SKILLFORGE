package dev.skillforge.app.media.domain;

import java.util.List;

/**
 * Résultat de l'encodage WebP d'une image uploadée : ses dimensions d'origine et une liste de
 * variantes responsives ({@code width → octets WebP}), de la plus petite à la taille d'origine.
 */
public record EncodedImage(int width, int height, List<Variant> variants) {

    public EncodedImage {
        variants = List.copyOf(variants);
    }

    /** Une variante responsive : largeur cible et contenu WebP encodé. */
    public record Variant(int width, byte[] webp) {
    }
}
