package dev.skillforge.app.media.domain;

import reactor.core.publisher.Mono;

/** Port sortant : stockage binaire des variantes WebP (volume de médias). */
public interface MediaStore {

    /** Écrit (en remplaçant) toutes les variantes de la clé. */
    Mono<Void> save(String key, EncodedImage image);

    /** Octets de la variante la plus proche (≥ largeur demandée, sinon la plus grande disponible). */
    Mono<byte[]> load(String key, int width);

    /** Supprime toutes les variantes de la clé (idempotent). */
    Mono<Void> delete(String key);
}
