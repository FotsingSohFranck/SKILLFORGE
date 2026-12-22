package dev.skillforge.evaluation.domain.port.in;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port entrant (apprenant) : signaler une question jugée erronée (SF-101c). */
public interface ReportQuestionUseCase {

    /** Enregistre un signalement et renvoie son identifiant. */
    Mono<UUID> report(UUID questionId, UUID reporterId, String reason);
}
