package dev.skillforge.evaluation.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.skillforge.evaluation.domain.mastery.AnswerOutcome;
import dev.skillforge.evaluation.domain.mastery.MasteryAttemptRecord;
import dev.skillforge.evaluation.domain.mastery.MasteryCompetency;
import dev.skillforge.evaluation.domain.mastery.MasteryEvent;
import dev.skillforge.evaluation.domain.mastery.MasteryOption;
import dev.skillforge.evaluation.domain.mastery.MasteryQuestion;
import dev.skillforge.evaluation.domain.mastery.MasterySession;
import dev.skillforge.evaluation.domain.mastery.MasteryStatus;
import dev.skillforge.evaluation.domain.mastery.MasteryStep;
import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.port.out.MasteryAttemptStore;
import dev.skillforge.evaluation.domain.port.out.MasteryTestRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

/** Déroulé complet start → réponses → fin, avec persistance en mémoire (rejeu du journal). */
class MasteryPlayServiceTest {

    private static final int M = 2; // chemin propre = 2 comps × 2 paliers × 2 = 8

    private final UUID nodeId = UUID.randomUUID();
    private final UUID testId = UUID.randomUUID();
    private final UUID learner = UUID.randomUUID();
    private final MasteryTest test = bank();
    private final FakeTests tests = new FakeTests(test, nodeId, testId);
    private final FakeAttempts attempts = new FakeAttempts();

    private final StartMasteryService startService = new StartMasteryService(tests, attempts);
    private final AnswerMasteryService answerService = new AnswerMasteryService(tests, attempts);

    private MasteryTest bank() {
        List<MasteryCompetency> comps = List.of(
                new MasteryCompetency("c0", "C0", 50), new MasteryCompetency("c1", "C1", 50));
        List<MasteryQuestion> qs = new ArrayList<>();
        for (String c : List.of("c0", "c1")) {
            for (int d = 1; d <= 2; d++) {
                for (int n = 0; n < 3; n++) {
                    qs.add(new MasteryQuestion(c, d, "st", "MCQ", "q" + c + d + n, null, "justif " + c + d + n,
                            "rappel " + c, List.of(new MasteryOption("bonne", true),
                            new MasteryOption("mauvaise", false))));
                }
            }
        }
        return new MasteryTest(testId, nodeId, "Épreuve caching", "obj", null, 8, M, 2, 100, comps, qs);
    }

    @Test
    void tout_juste_termine_en_8_questions_et_reussit() {
        MasterySession session = startService.start(learner, nodeId).block();
        assertNotNull(session);
        assertNotNull(session.step().question(), "une première question est servie");

        MasteryStep step = session.step();
        while (step.question() != null) {
            AnswerOutcome out = answerService.answer(learner, session.attemptId(), List.of(0)).block();
            assertNotNull(out);
            assertTrue(out.correct());
            assertNotNull(out.justification(), "la justification est révélée après réponse");
            step = out.next();
        }
        assertEquals(MasteryStatus.PASSED, step.status());
        assertEquals(8, step.served());
        assertEquals(8, step.correctTotal());
        assertEquals(1.0, step.masteryProgress(), 1e-9);
    }

    @Test
    void une_erreur_declenche_remediation_et_ne_fait_pas_progresser() {
        MasterySession session = startService.start(learner, nodeId).block();
        AnswerOutcome out = answerService.answer(learner, session.attemptId(), List.of(1)).block();

        assertNotNull(out);
        assertFalse(out.correct(), "l'option 1 est fausse");
        assertEquals("rappel c0", out.remediation(), "un rappel de remédiation est fourni");
        assertEquals(0, out.next().correctTotal(), "une mauvaise réponse ne fait pas progresser la maîtrise");
        assertTrue(out.next().question().remediation(), "la question suivante est du renfort");
        assertEquals(MasteryStatus.IN_PROGRESS, out.next().status());
    }

    @Test
    void reprise_rejoue_le_journal_sans_perdre_la_progression() {
        MasterySession session = startService.start(learner, nodeId).block();
        answerService.answer(learner, session.attemptId(), List.of(0)).block();
        answerService.answer(learner, session.attemptId(), List.of(0)).block();

        GetMasteryStateService stateService = new GetMasteryStateService(tests, attempts);
        MasterySession resumed = stateService.state(learner, session.attemptId()).block();
        assertNotNull(resumed);
        assertEquals(2, resumed.step().correctTotal(), "les 2 bonnes réponses sont rejouées");
        assertEquals(MasteryStatus.IN_PROGRESS, resumed.step().status());
        assertNotNull(resumed.step().question(), "la question courante est reconstituée");
    }

    // --- Ports en mémoire ---

    private static final class FakeTests implements MasteryTestRepository {
        private final MasteryTest test;
        private final UUID nodeId;
        private final UUID testId;

        FakeTests(MasteryTest test, UUID nodeId, UUID testId) {
            this.test = test;
            this.nodeId = nodeId;
            this.testId = testId;
        }

        @Override
        public Mono<MasteryTest> findByNode(UUID node) {
            return node.equals(nodeId) ? Mono.just(test) : Mono.empty();
        }

        @Override
        public Mono<MasteryTest> findById(UUID id) {
            return id.equals(testId) ? Mono.just(test) : Mono.empty();
        }

        @Override
        public Mono<Boolean> existsByNode(UUID node) {
            return Mono.just(node.equals(nodeId));
        }
    }

    private static final class FakeAttempts implements MasteryAttemptStore {
        private final Map<UUID, MasteryAttemptRecord> store = new HashMap<>();

        @Override
        public Mono<MasteryAttemptRecord> create(UUID testId, UUID learnerId) {
            UUID id = UUID.randomUUID();
            MasteryAttemptRecord rec = new MasteryAttemptRecord(id, testId, learnerId,
                    MasteryStatus.IN_PROGRESS, List.of());
            store.put(id, rec);
            return Mono.just(rec);
        }

        @Override
        public Mono<MasteryAttemptRecord> findOwned(UUID attemptId, UUID learnerId) {
            MasteryAttemptRecord rec = store.get(attemptId);
            return rec != null && rec.learnerId().equals(learnerId) ? Mono.just(rec) : Mono.empty();
        }

        @Override
        public Mono<Void> update(UUID attemptId, List<MasteryEvent> events, MasteryStatus status, boolean finished) {
            MasteryAttemptRecord cur = store.get(attemptId);
            store.put(attemptId, new MasteryAttemptRecord(attemptId, cur.testId(), cur.learnerId(), status, events));
            return Mono.empty();
        }
    }
}
