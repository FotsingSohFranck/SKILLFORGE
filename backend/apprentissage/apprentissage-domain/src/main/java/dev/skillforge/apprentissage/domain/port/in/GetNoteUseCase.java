package dev.skillforge.apprentissage.domain.port.in;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Récupère la note de l'apprenant sur une cible donnée (vide si aucune). */
public interface GetNoteUseCase {
    Mono<Note> get(LearnerId learner, NoteTarget target, UUID targetId);
}
