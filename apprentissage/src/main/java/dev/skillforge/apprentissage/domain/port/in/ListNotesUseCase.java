package dev.skillforge.apprentissage.domain.port.in;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import reactor.core.publisher.Flux;

/** Liste toutes les notes d'un apprenant (ordonnées par parcours, nœud, puis récence). */
public interface ListNotesUseCase {
    Flux<Note> list(LearnerId learner);
}
