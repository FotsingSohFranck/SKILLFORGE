package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.NotFoundException;
import dev.skillforge.evaluation.domain.mastery.MasteryRun;
import dev.skillforge.evaluation.domain.mastery.MasterySession;
import dev.skillforge.evaluation.domain.mastery.MasteryStep;
import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.port.in.StartMasteryUseCase;
import dev.skillforge.evaluation.domain.port.out.MasteryAttemptStore;
import dev.skillforge.evaluation.domain.port.out.MasteryTestRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Démarre une tentative : crée le journal vide et sert la première question. */
public class StartMasteryService implements StartMasteryUseCase {

    private final MasteryTestRepository tests;
    private final MasteryAttemptStore attempts;

    public StartMasteryService(MasteryTestRepository tests, MasteryAttemptStore attempts) {
        this.tests = tests;
        this.attempts = attempts;
    }

    @Override
    public Mono<MasterySession> start(UUID learnerId, UUID nodeId) {
        return tests.findByNode(nodeId)
                .switchIfEmpty(Mono.error(new NotFoundException(
                        "MASTERY_NOT_FOUND", "Aucune épreuve de maîtrise pour ce nœud : " + nodeId)))
                .flatMap(test -> attempts.create(test.id(), learnerId)
                        .map(rec -> session(rec.id(), test)));
    }

    private MasterySession session(UUID attemptId, MasteryTest test) {
        MasteryStep step = MasteryRuns.step(new MasteryRun(test), test);
        return new MasterySession(attemptId, test.title(), test.objective(), test.introConcept(),
                test.passTarget(), test.competencies(), step);
    }
}
