package dev.skillforge.apprentissage.application;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import dev.skillforge.apprentissage.domain.port.in.ListNotesUseCase;
import dev.skillforge.apprentissage.domain.port.out.NoteStore;
import reactor.core.publisher.Flux;

public class ListNotesService implements ListNotesUseCase {

    private final NoteStore notes;

    public ListNotesService(NoteStore notes) {
        this.notes = notes;
    }

    @Override
    public Flux<Note> list(LearnerId learner) {
        return notes.findByLearner(learner);
    }
}
