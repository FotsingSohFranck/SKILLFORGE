package dev.skillforge.evaluation.domain.port.in;

import dev.skillforge.evaluation.domain.mastery.MasterySession;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Reprend une tentative existante : rejoue le journal et renvoie la question courante. */
public interface GetMasteryStateUseCase {
    Mono<MasterySession> state(UUID learnerId, UUID attemptId);
}
