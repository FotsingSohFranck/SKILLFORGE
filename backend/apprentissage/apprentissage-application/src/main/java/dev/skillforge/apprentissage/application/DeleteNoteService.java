package dev.skillforge.apprentissage.application;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import dev.skillforge.apprentissage.domain.port.in.DeleteNoteUseCase;
import dev.skillforge.apprentissage.domain.port.out.NoteStore;
import reactor.core.publisher.Mono;

import java.util.UUID;

public class DeleteNoteService implements DeleteNoteUseCase {

    private final NoteStore notes;

    public DeleteNoteService(NoteStore notes) {
        this.notes = notes;
    }

    @Override
    public Mono<Boolean> delete(LearnerId learner, NoteTarget target, UUID targetId) {
        return notes.delete(learner, target, targetId);
    }
}
