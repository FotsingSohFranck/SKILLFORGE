package dev.skillforge.evaluation.domain.port.in;

import dev.skillforge.evaluation.domain.mastery.MasterySession;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Démarre une tentative d'épreuve de maîtrise sur un nœud et renvoie la première question. */
public interface StartMasteryUseCase {
    Mono<MasterySession> start(UUID learnerId, UUID nodeId);
}
