package dev.skillforge.apprentissage.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Corps de requête : création/mise à jour d'une note.
 * {@code targetType} = NODE | LESSON. {@code roadmapId}/{@code nodeId} situent la note
 * pour l'index (pour une note de nœud, {@code nodeId == targetId}).
 */
public record UpsertNoteRequest(
        @NotBlank String targetType,
        @NotNull UUID targetId,
        @NotNull UUID roadmapId,
        @NotNull UUID nodeId,
        @NotBlank @Size(max = 10_000) String body) {
}
