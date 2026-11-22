package dev.skillforge.apprentissage.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Note personnelle d'un apprenant, rattachée à un nœud ou à une leçon.
 * {@code roadmapId} et {@code nodeId} sont dénormalisés (réfs souples) pour classer
 * l'index « Mes notes » par parcours puis par nœud sans jointure inter-contexte.
 * Pour une note de nœud, {@code nodeId == targetId}.
 */
public record Note(
        NoteTarget targetType,
        UUID targetId,
        UUID roadmapId,
        UUID nodeId,
        String body,
        Instant updatedAt) {
}
