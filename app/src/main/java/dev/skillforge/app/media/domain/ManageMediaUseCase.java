package dev.skillforge.app.media.domain;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Cas d'usage : remplacer, lister, supprimer et servir les images configurées en admin. */
public interface ManageMediaUseCase {

    Mono<MediaOverride> upload(String key, byte[] source);

    Flux<MediaOverride> list();

    Mono<Void> remove(String key);

    Mono<byte[]> loadVariant(String key, int width);
}
