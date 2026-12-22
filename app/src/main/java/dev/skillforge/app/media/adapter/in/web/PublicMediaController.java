package dev.skillforge.app.media.adapter.in.web;

import dev.skillforge.app.media.domain.ManageMediaUseCase;
import dev.skillforge.app.media.domain.MediaOverride;
import dev.skillforge.common.api.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * Lecture publique des images configurées (consommées par la landing, les couvertures, les leçons).
 * {@code GET /api/v1/media} liste les clés remplacées (pour que le front choisisse l'image serveur
 * ou l'image figée) ; {@code GET /api/v1/media/{width}/{*key}} sert la variante WebP la plus proche.
 */
@RestController
@RequestMapping("/api/v1/media")
public class PublicMediaController {

    private final ManageMediaUseCase useCase;

    public PublicMediaController(ManageMediaUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public Mono<ApiResponse<List<String>>> keys() {
        return useCase.list().map(MediaOverride::imageKey).collectList().map(ApiResponse::ok);
    }

    @GetMapping("/{width}/{*key}")
    public Mono<ResponseEntity<byte[]>> serve(@PathVariable int width, @PathVariable String key) {
        return useCase.loadVariant(stripLeadingSlash(key), width)
                .map(bytes -> ResponseEntity.ok()
                        .contentType(MediaType.valueOf("image/webp"))
                        .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                        .body(bytes));
    }

    private static String stripLeadingSlash(String key) {
        return key != null && key.startsWith("/") ? key.substring(1) : key;
    }
}
