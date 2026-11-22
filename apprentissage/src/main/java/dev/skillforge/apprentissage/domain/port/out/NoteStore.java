package dev.skillforge.apprentissage.domain.port.out;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port sortant : persistance des notes personnelles. */
public interface NoteStore {

    /** Insère ou met à jour la note sur la cible ; renvoie la note enregistrée. */
    Mono<Note> upsert(LearnerId learner, NoteTarget target, UUID targetId, UUID roadmapId, UUID nodeId, String body);

    /** Supprime la note ; renvoie {@code true} si une ligne a été supprimée. */
    Mono<Boolean> delete(LearnerId learner, NoteTarget target, UUID targetId);

    Flux<Note> findByLearner(LearnerId learner);

    Mono<Note> findOne(LearnerId learner, NoteTarget target, UUID targetId);
}
