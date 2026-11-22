package dev.skillforge.apprentissage.adapter.in.web;

import dev.skillforge.apprentissage.adapter.in.web.dto.NoteDto;
import dev.skillforge.apprentissage.adapter.in.web.dto.UpsertNoteRequest;
import dev.skillforge.apprentissage.adapter.in.web.mapper.LearningWebMapper;
import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import dev.skillforge.apprentissage.domain.port.in.DeleteNoteUseCase;
import dev.skillforge.apprentissage.domain.port.in.GetNoteUseCase;
import dev.skillforge.apprentissage.domain.port.in.ListNotesUseCase;
import dev.skillforge.apprentissage.domain.port.in.UpsertNoteUseCase;
import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.common.error.BusinessRuleException;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

/** Carnet de notes personnel de l'apprenant courant (principal = userId). */
@RestController
@RequestMapping("/api/v1/notes")
public class NotesController {

    private final UpsertNoteUseCase upsertNote;
    private final DeleteNoteUseCase deleteNote;
    private final ListNotesUseCase listNotes;
    private final GetNoteUseCase getNote;

    public NotesController(UpsertNoteUseCase upsertNote, DeleteNoteUseCase deleteNote,
                           ListNotesUseCase listNotes, GetNoteUseCase getNote) {
        this.upsertNote = upsertNote;
        this.deleteNote = deleteNote;
        this.listNotes = listNotes;
        this.getNote = getNote;
    }

    /** Toutes les notes de l'apprenant (le front les regroupe par parcours → nœud). */
    @GetMapping
    public Mono<ApiResponse<List<NoteDto>>> list(Principal principal) {
        return listNotes.list(learner(principal))
                .map(LearningWebMapper::toDto)
                .collectList()
                .map(ApiResponse::ok);
    }

    /** Note courante sur une cible (vide → payload null). */
    @GetMapping("/by-target")
    public Mono<ApiResponse<NoteDto>> byTarget(Principal principal,
                                               @RequestParam String targetType,
                                               @RequestParam UUID targetId) {
        return getNote.get(learner(principal), parseTarget(targetType), targetId)
                .map(LearningWebMapper::toDto)
                .map(ApiResponse::ok)
                .switchIfEmpty(Mono.just(ApiResponse.<NoteDto>ok(null)));
    }

    /** Crée ou met à jour la note sur la cible. */
    @PutMapping
    public Mono<ApiResponse<NoteDto>> upsert(Principal principal, @Valid @RequestBody UpsertNoteRequest request) {
        return upsertNote.upsert(learner(principal), parseTarget(request.targetType()), request.targetId(),
                        request.roadmapId(), request.nodeId(), request.body())
                .map(LearningWebMapper::toDto)
                .map(ApiResponse::ok);
    }

    /** Supprime la note sur la cible ; payload = true si une note a été retirée. */
    @DeleteMapping
    public Mono<ApiResponse<Boolean>> delete(Principal principal,
                                             @RequestParam String targetType,
                                             @RequestParam UUID targetId) {
        return deleteNote.delete(learner(principal), parseTarget(targetType), targetId)
                .map(ApiResponse::ok);
    }

    private static LearnerId learner(Principal principal) {
        return new LearnerId(UUID.fromString(principal.getName()));
    }

    private static NoteTarget parseTarget(String value) {
        try {
            return NoteTarget.valueOf(value.trim().toUpperCase());
        } catch (RuntimeException ex) {
            throw new BusinessRuleException("INVALID_NOTE_TARGET",
                    "Cible de note invalide : " + value + " (attendu : NODE | LESSON).");
        }
    }
}
