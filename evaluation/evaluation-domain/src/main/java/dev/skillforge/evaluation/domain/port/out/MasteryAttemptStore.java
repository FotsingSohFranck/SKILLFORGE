package dev.skillforge.evaluation.domain.port.out;

import dev.skillforge.evaluation.domain.mastery.MasteryAttemptRecord;
import dev.skillforge.evaluation.domain.mastery.MasteryEvent;
import dev.skillforge.evaluation.domain.mastery.MasteryStatus;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/** Port sortant : persistance des tentatives d'épreuve de maîtrise (journal d'événements). */
public interface MasteryAttemptStore {

    Mono<MasteryAttemptRecord> create(UUID testId, UUID learnerId);

    Mono<MasteryAttemptRecord> findOwned(UUID attemptId, UUID learnerId);

    Mono<Void> update(UUID attemptId, List<MasteryEvent> events, MasteryStatus status, boolean finished);
}
