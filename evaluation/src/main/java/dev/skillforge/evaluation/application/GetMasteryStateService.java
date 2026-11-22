package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.NotFoundException;
import dev.skillforge.evaluation.domain.mastery.MasteryRun;
import dev.skillforge.evaluation.domain.mastery.MasterySession;
import dev.skillforge.evaluation.domain.mastery.MasteryStep;
import dev.skillforge.evaluation.domain.port.in.GetMasteryStateUseCase;
import dev.skillforge.evaluation.domain.port.out.MasteryAttemptStore;
import dev.skillforge.evaluation.domain.port.out.MasteryTestRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Reprend une tentative : rejoue le journal et renvoie la question courante (ou la fin). */
public class GetMasteryStateService implements GetMasteryStateUseCase {

    private final MasteryTestRepository tests;
    private final MasteryAttemptStore attempts;

    public GetMasteryStateService(MasteryTestRepository tests, MasteryAttemptStore attempts) {
        this.tests = tests;
        this.attempts = attempts;
    }

    @Override
    public Mono<MasterySession> state(UUID learnerId, UUID attemptId) {
        return attempts.findOwned(attemptId, learnerId)
                .switchIfEmpty(Mono.error(new NotFoundException(
                        "MASTERY_ATTEMPT_NOT_FOUND", "Tentative introuvable : " + attemptId)))
                .flatMap(rec -> tests.findById(rec.testId())
                        .switchIfEmpty(Mono.error(new NotFoundException(
                                "MASTERY_NOT_FOUND", "Épreuve introuvable : " + rec.testId())))
                        .map(test -> {
                            MasteryRun run = MasteryRuns.replay(test, rec.events());
                            MasteryStep step = MasteryRuns.step(run, test);
                            return new MasterySession(rec.id(), test.title(), test.objective(),
                                    test.introConcept(), test.passTarget(), test.competencies(), step);
                        }));
    }
}
