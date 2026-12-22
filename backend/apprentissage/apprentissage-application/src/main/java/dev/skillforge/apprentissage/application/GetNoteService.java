package dev.skillforge.apprentissage.application;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import dev.skillforge.apprentissage.domain.port.in.GetNoteUseCase;
import dev.skillforge.apprentissage.domain.port.out.NoteStore;
import reactor.core.publisher.Mono;

import java.util.UUID;

public class GetNoteService implements GetNoteUseCase {

    private final NoteStore notes;

    public GetNoteService(NoteStore notes) {
        this.notes = notes;
    }

    @Override
    public Mono<Note> get(LearnerId learner, NoteTarget target, UUID targetId) {
        return notes.findOne(learner, target, targetId);
    }
}
