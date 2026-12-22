package dev.skillforge.apprentissage.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

/** Représentation web d'une note personnelle (classable par parcours → nœud). */
public record NoteDto(
        String targetType,
        UUID targetId,
        UUID roadmapId,
        UUID nodeId,
        String body,
        Instant updatedAt) {
}
