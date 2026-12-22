package dev.skillforge.evaluation.domain.port.out;

import dev.skillforge.evaluation.domain.moderation.QuestionReportView;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port sortant : persistance des signalements de questions (SF-101c). */
public interface QuestionReportStore {

    Mono<UUID> create(UUID questionId, UUID reporterId, String reason);

    /** Liste enrichie ; {@code status} nul/vide = tous statuts. */
    Flux<QuestionReportView> listByStatus(String status);

    Mono<QuestionReportView> updateStatus(UUID id, String status, UUID resolverId);
}
