package dev.skillforge.apprentissage.domain.port.in;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Supprime la note de l'apprenant sur une cible. Renvoie {@code true} si une note a été retirée. */
public interface DeleteNoteUseCase {
    Mono<Boolean> delete(LearnerId learner, NoteTarget target, UUID targetId);
}
