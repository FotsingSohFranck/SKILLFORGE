package dev.skillforge.apprentissage.application;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import dev.skillforge.apprentissage.domain.port.in.UpsertNoteUseCase;
import dev.skillforge.apprentissage.domain.port.out.NoteStore;
import reactor.core.publisher.Mono;

import java.util.UUID;

public class UpsertNoteService implements UpsertNoteUseCase {

    private final NoteStore notes;

    public UpsertNoteService(NoteStore notes) {
        this.notes = notes;
    }

    @Override
    public Mono<Note> upsert(LearnerId learner, NoteTarget target, UUID targetId, UUID roadmapId, UUID nodeId,
                             String body) {
        return notes.upsert(learner, target, targetId, roadmapId, nodeId, body);
    }
}
