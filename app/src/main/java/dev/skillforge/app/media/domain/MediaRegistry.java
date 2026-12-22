package dev.skillforge.app.media.domain;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Port sortant : registre des images remplacées (métadonnées en base). */
public interface MediaRegistry {

    Flux<MediaOverride> list();

    Mono<MediaOverride> upsert(MediaOverride override);

    Mono<Void> remove(String key);
}
