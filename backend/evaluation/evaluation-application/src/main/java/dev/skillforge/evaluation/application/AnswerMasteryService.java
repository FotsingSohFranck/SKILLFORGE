package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.NotFoundException;
import dev.skillforge.evaluation.domain.mastery.AnswerOutcome;
import dev.skillforge.evaluation.domain.mastery.MasteryEvent;
import dev.skillforge.evaluation.domain.mastery.MasteryQuestion;
import dev.skillforge.evaluation.domain.mastery.MasteryRun;
import dev.skillforge.evaluation.domain.mastery.MasteryStatus;
import dev.skillforge.evaluation.domain.mastery.MasteryStep;
import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.mastery.ServedQuestion;
import dev.skillforge.evaluation.domain.port.in.AnswerMasteryUseCase;
import dev.skillforge.evaluation.domain.port.out.MasteryAttemptStore;
import dev.skillforge.evaluation.domain.port.out.MasteryTestRepository;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Applique une réponse à la question courante : rejoue le journal pour retrouver l'état, corrige,
 * fait progresser (ou non) la maîtrise, journalise l'événement, persiste et renvoie l'étape suivante.
 */
public class AnswerMasteryService implements AnswerMasteryUseCase {

    private final MasteryTestRepository tests;
    private final MasteryAttemptStore attempts;

    public AnswerMasteryService(MasteryTestRepository tests, MasteryAttemptStore attempts) {
        this.tests = tests;
        this.attempts = attempts;
    }

    @Override
    public Mono<AnswerOutcome> answer(UUID learnerId, UUID attemptId, List<Integer> chosenOptions) {
        List<Integer> chosen = chosenOptions == null ? List.of() : chosenOptions;
        return attempts.findOwned(attemptId, learnerId)
                .switchIfEmpty(Mono.error(new NotFoundException(
                        "MASTERY_ATTEMPT_NOT_FOUND", "Tentative introuvable : " + attemptId)))
                .flatMap(rec -> tests.findById(rec.testId())
                        .switchIfEmpty(Mono.error(new NotFoundException(
                                "MASTERY_NOT_FOUND", "Épreuve introuvable : " + rec.testId())))
                        .flatMap(test -> applyAnswer(rec.id(), rec.events(), test, chosen)));
    }

    private Mono<AnswerOutcome> applyAnswer(UUID attemptId, List<MasteryEvent> journal, MasteryTest test,
                                            List<Integer> chosen) {
        MasteryRun run = MasteryRuns.replay(test, journal);
        ServedQuestion served = run.next();
        if (served == null) {
            // Déjà terminée : réponse sans effet, on renvoie l'état final.
            return Mono.just(new AnswerOutcome(false, false, null, null, MasteryRuns.step(run, test)));
        }
        MasteryQuestion question = test.questions().get(served.questionIndex());
        boolean answeredCorrect = question.isCorrect(chosen);
        boolean graded = !served.remediation();
        boolean engineValue = graded ? answeredCorrect : true; // renfort : simple accusé
        run.answer(engineValue);

        List<MasteryEvent> updated = new ArrayList<>(journal);
        updated.add(new MasteryEvent(served.questionIndex(), served.remediation(), engineValue));
        MasteryStep next = MasteryRuns.step(run, test);
        boolean finished = run.status() != MasteryStatus.IN_PROGRESS;
        String remediationNote = answeredCorrect ? null : question.remediation();

        return attempts.update(attemptId, updated, run.status(), finished)
                .thenReturn(new AnswerOutcome(answeredCorrect, graded, question.justification(),
                        remediationNote, next));
    }
}
