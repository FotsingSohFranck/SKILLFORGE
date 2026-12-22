package dev.skillforge.apprentissage.domain.port.in;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Crée ou met à jour la note de l'apprenant sur une cible (une seule note par cible). */
public interface UpsertNoteUseCase {
    Mono<Note> upsert(LearnerId learner, NoteTarget target, UUID targetId, UUID roadmapId, UUID nodeId, String body);
}
