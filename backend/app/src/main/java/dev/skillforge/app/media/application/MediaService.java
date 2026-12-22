package dev.skillforge.app.media.application;

import dev.skillforge.app.media.domain.ImageEncoder;
import dev.skillforge.app.media.domain.ManageMediaUseCase;
import dev.skillforge.app.media.domain.MediaKey;
import dev.skillforge.app.media.domain.MediaOverride;
import dev.skillforge.app.media.domain.MediaRegistry;
import dev.skillforge.app.media.domain.MediaStore;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Orchestration des images configurables (Lot C) : valide la clé, encode en WebP, stocke les
 * variantes sur le volume puis enregistre les métadonnées. La suppression retire les deux.
 */
public class MediaService implements ManageMediaUseCase {

    private final ImageEncoder encoder;
    private final MediaStore store;
    private final MediaRegistry registry;

    public MediaService(ImageEncoder encoder, MediaStore store, MediaRegistry registry) {
        this.encoder = encoder;
        this.store = store;
        this.registry = registry;
    }

    @Override
    public Mono<MediaOverride> upload(String rawKey, byte[] source) {
        return Mono.fromCallable(() -> MediaKey.sanitize(rawKey))
                .flatMap(key -> encoder.toWebpVariants(source)
                        .flatMap(image -> store.save(key, image)
                                .then(registry.upsert(
                                        new MediaOverride(key, image.width(), image.height(), Instant.now())))));
    }

    @Override
    public Flux<MediaOverride> list() {
        return registry.list();
    }

    @Override
    public Mono<Void> remove(String rawKey) {
        return Mono.fromCallable(() -> MediaKey.sanitize(rawKey))
                .flatMap(key -> store.delete(key).then(registry.remove(key)));
    }

    @Override
    public Mono<byte[]> loadVariant(String rawKey, int width) {
        return Mono.fromCallable(() -> MediaKey.sanitize(rawKey))
                .flatMap(key -> store.load(key, width));
    }
}
