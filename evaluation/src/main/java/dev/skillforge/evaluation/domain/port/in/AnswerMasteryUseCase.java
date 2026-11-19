package dev.skillforge.evaluation.domain.port.in;

import dev.skillforge.evaluation.domain.mastery.AnswerOutcome;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/** Répond à la question courante d'une tentative ; renvoie le verdict et l'étape suivante. */
public interface AnswerMasteryUseCase {
    Mono<AnswerOutcome> answer(UUID learnerId, UUID attemptId, List<Integer> chosenOptions);
}
