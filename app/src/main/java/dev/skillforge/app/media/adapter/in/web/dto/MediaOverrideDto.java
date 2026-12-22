package dev.skillforge.app.media.adapter.in.web.dto;

import dev.skillforge.app.media.domain.MediaOverride;

/** DTO web d'une image remplacée (métadonnées, pour la console admin). */
public record MediaOverrideDto(String imageKey, int width, int height, String updatedAt) {

    public static MediaOverrideDto from(MediaOverride o) {
        return new MediaOverrideDto(o.imageKey(), o.width(), o.height(), o.updatedAt().toString());
    }
}
