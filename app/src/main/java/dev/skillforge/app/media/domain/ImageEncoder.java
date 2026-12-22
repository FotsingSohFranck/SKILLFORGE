package dev.skillforge.app.media.domain;

import reactor.core.publisher.Mono;

/** Port sortant : encode une image source (JPEG/PNG/WebP) en variantes WebP responsives. */
public interface ImageEncoder {

    Mono<EncodedImage> toWebpVariants(byte[] source);
}
