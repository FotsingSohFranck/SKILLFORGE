package dev.skillforge.app.importing.application;

import dev.skillforge.app.importing.domain.ImportReport;
import dev.skillforge.app.importing.domain.ParcoursBundle;
import dev.skillforge.app.importing.domain.ParcoursBundle.ChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.ExamDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.ExamItemDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.FinalChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.LessonDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.MasteryDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.NodeContentDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.OptionDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.PracticalDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuestionDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuizDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.SectionDoc;
import dev.skillforge.catalogue.domain.model.Certification;
import dev.skillforge.catalogue.domain.model.ExamDomain;
import dev.skillforge.catalogue.domain.model.Node;
import dev.skillforge.catalogue.domain.model.NodeImportance;
import dev.skillforge.catalogue.domain.model.RoadmapGraph;
import dev.skillforge.catalogue.domain.model.RoadmapId;
import dev.skillforge.catalogue.domain.port.in.GetCertificationUseCase;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.catalogue.domain.port.in.IngestRoadmapUseCase;
import dev.skillforge.catalogue.domain.port.in.RoadmapImport;
import dev.skillforge.challenge.domain.model.ScenarioDefinition;
import dev.skillforge.challenge.domain.model.ScenarioRef;
import dev.skillforge.challenge.domain.port.in.ImportScenarioUseCase;
import dev.skillforge.contenu.domain.model.Lesson;
import dev.skillforge.contenu.domain.model.LessonId;
import dev.skillforge.contenu.domain.port.in.IngestNodeContentUseCase;
import dev.skillforge.contenu.domain.port.in.ListNodeLessonsUseCase;
import dev.skillforge.contenu.domain.port.in.NodeContentImport;
import dev.skillforge.evaluation.domain.model.ChallengeId;
import dev.skillforge.evaluation.domain.model.ExamId;
import dev.skillforge.evaluation.domain.model.Question;
import dev.skillforge.evaluation.domain.model.QuestionId;
import dev.skillforge.evaluation.domain.model.QuestionType;
import dev.skillforge.evaluation.domain.model.Quiz;
import dev.skillforge.evaluation.domain.model.QuizId;
import dev.skillforge.evaluation.domain.port.in.ChallengeImport;
import dev.skillforge.evaluation.domain.port.in.ExamImport;
import dev.skillforge.evaluation.domain.port.in.GetQuizUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestChallengeUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestExamUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestMasteryUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestQuizUseCase;
import dev.skillforge.evaluation.domain.port.in.MasteryImport;
import dev.skillforge.evaluation.domain.port.in.QuizImport;
import dev.skillforge.lab.domain.port.in.ImportPracticalTaskUseCase;
import dev.skillforge.lab.domain.port.in.PracticalTaskImport;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportParcoursServiceTest {

    private static final UUID NODE_UUID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID LESSON_UUID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID ROADMAP_UUID = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID CERT_UUID = UUID.fromString("44444444-4444-4444-8444-444444444444");
    private static final UUID DOMAIN_UUID = UUID.fromString("55555555-5555-4555-8555-555555555555");
    private static final UUID QUESTION_UUID = UUID.fromString("66666666-6666-4666-8666-666666666666");

    private final FakeIngestRoadmap ingestRoadmap = new FakeIngestRoadmap();
    private final FakeGetGraph getGraph = new FakeGetGraph();
    private final FakeIngestContent ingestContent = new FakeIngestContent();
    private final FakeListLessons listLessons = new FakeListLessons();
    private final FakeIngestQuiz ingestQuiz = new FakeIngestQuiz();
    private final FakeIngestChallenge ingestChallenge = new FakeIngestChallenge();
    private final FakeImportScenario importScenario = new FakeImportScenario();
    private final FakeIngestMastery ingestMastery = new FakeIngestMastery();
    private final FakeImportPractical importPractical = new FakeImportPractical();
    private final FakeGetCertification getCertification = new FakeGetCertification();
    private final FakeGetQuiz getQuiz = new FakeGetQuiz();
    private final FakeIngestExam ingestExam = new FakeIngestExam();

    private ImportParcoursService service() {
        return new ImportParcoursService(
                ingestRoadmap, getGraph, ingestContent, listLessons, ingestQuiz, ingestChallenge,
                importScenario, ingestMastery, importPractical, getCertification, getQuiz, ingestExam);
    }

    private static ParcoursBundle bundle(String contentNode) {
        return new ParcoursBundle(
                new RoadmapImport("docker", "Docker", null, "TECH", 0, null,
                        List.of(), List.of(), List.of()),
                List.of(new NodeContentDoc(contentNode, List.of(new LessonDoc("l1", "Leçon 1", 0,
                        List.of(new SectionDoc("QUIZ", 0, null, null, null, null, null, "r1")))))),
                List.of(new QuizDoc("r1", "n1", "l1", "Quiz 1", "desc",
                        List.of(new QuestionDoc("MCQ", "p ?", "just", 0,
                                List.of(new OptionDoc("a", true, 0), new OptionDoc("b", false, 1)))))),
                List.of(new ChallengeDoc("n1", "l1", "Défi 1", "énoncé", "skel", "sol",
                        List.of("kp"), "java")),
                List.of(new FinalChallengeDoc("n1", "sc1", "Mission", "obj", "brief",
                        List.of("c"), Map.of("c", 100), 80, 60, "start",
                        List.of(), List.of(), null, null)),
                List.of(new MasteryDoc("n1", "m1", "Maîtrise", "obj", null, 20, 2, 3, 5,
                        List.of(), List.of())),
                List.of(new PracticalDoc("n1", "Pratique", "img", "instr", null, "test -f x",
                        null, null, null)),
                List.of(new ExamDoc("Exam 1", "MIXED", 60, 70.0, List.of(
                        new ExamItemDoc("D1", "MCQ", "r1", 0, null, null, 1.0, 0),
                        new ExamItemDoc("D1", "TASK", null, null, "fais x", "x", 2.0, 1)))));
    }

    @Test
    void import_complet_resout_les_refs_et_rapporte_les_succes() {
        ImportReport report = service().importParcours(bundle("n1")).block();

        // roadmap + content + quiz + challenge + final-challenge + mastery + practical + exam
        assertEquals(8, report.imported());
        assertEquals(0, report.failed());

        // Parité clé : l'id du quiz importé == l'id injecté dans la section de contenu.
        UUID expectedQuizId = DeterministicUuids.quizId("docker", "r1");
        assertEquals(expectedQuizId, ingestQuiz.captured.id());
        assertEquals(expectedQuizId, ingestContent.captured.lessons().get(0).sections().get(0).quizId());

        // Résolutions nœud / leçon.
        assertEquals(NODE_UUID, ingestQuiz.captured.nodeId());
        assertEquals(LESSON_UUID, ingestQuiz.captured.lessonId());
        assertEquals(NODE_UUID, ingestChallenge.captured.nodeId());
        assertEquals(NODE_UUID, importScenario.captured.nodeId());
        assertEquals("sc1", importScenario.captured.scenarioKey());
        assertEquals(NODE_UUID, ingestMastery.captured.nodeId());

        // Pratique : défauts appliqués (timeout null -> 900, requiresPractical null -> false).
        assertEquals(NODE_UUID, importPractical.captured.nodeId());
        assertEquals(900, importPractical.captured.timeoutSeconds());
        assertFalse(importPractical.captured.requiresPractical());

        // Examen : id déterministe, certification + domaine résolus, item MCQ relié à la question.
        assertEquals(DeterministicUuids.examId("docker", "Exam 1"), ingestExam.captured.id());
        assertEquals(CERT_UUID, ingestExam.captured.certificationId());
        assertEquals(2, ingestExam.captured.items().size());
        ExamImport.ItemImport mcq = ingestExam.captured.items().get(0);
        assertEquals("MCQ", mcq.kind());
        assertEquals(DOMAIN_UUID, mcq.examDomainId());
        assertEquals(QUESTION_UUID, mcq.questionId());
        ExamImport.ItemImport task = ingestExam.captured.items().get(1);
        assertEquals("TASK", task.kind());
        assertEquals("fais x", task.prompt());
    }

    @Test
    void validate_dryRun_ne_persiste_rien() {
        ImportReport report = service().validate(bundle("n1")).block();

        // Dry-run : aucun use case de persistance n'est appelé.
        assertNull(ingestQuiz.captured);
        assertNull(ingestContent.captured);
        assertNull(ingestMastery.captured);
        assertNull(ingestExam.captured);
        // Le rapport reste produit (le fixture déclare un roadmap sans nœuds -> refs signalées).
        assertTrue(report.failed() > 0);
    }

    @Test
    void noeud_absent_du_graphe_consigne_une_erreur_et_continue() {
        ImportReport report = service().importParcours(bundle("fantome")).block();

        assertNull(ingestContent.captured, "le contenu d'un nœud introuvable ne doit pas être importé");
        assertTrue(report.entries().stream()
                .anyMatch(e -> "content".equals(e.type()) && e.isError()));
        assertTrue(report.entries().stream()
                .anyMatch(e -> "roadmap".equals(e.type()) && !e.isError()));
        assertTrue(report.failed() >= 1);
    }

    @Test
    void roadmap_en_echec_interrompt_et_rapporte() {
        ingestRoadmap.fail = true;

        ImportReport report = service().importParcours(bundle("n1")).block();

        assertEquals(0, report.imported());
        assertEquals(1, report.failed());
        assertEquals(1, report.entries().size());
        assertEquals("roadmap", report.entries().get(0).type());
        assertNull(ingestContent.captured);
        assertNull(ingestExam.captured);
    }

    // --- Fakes ---

    static final class FakeIngestRoadmap implements IngestRoadmapUseCase {
        boolean fail;

        @Override
        public Mono<RoadmapId> ingest(RoadmapImport command) {
            return fail ? Mono.error(new IllegalStateException("boom roadmap"))
                    : Mono.just(new RoadmapId(ROADMAP_UUID));
        }
    }

    static final class FakeGetGraph implements GetRoadmapGraphUseCase {
        @Override
        public Mono<RoadmapGraph> getBySlug(String slug) {
            Node n1 = new Node(new dev.skillforge.catalogue.domain.model.NodeId(NODE_UUID),
                    new RoadmapId(ROADMAP_UUID), null, "n1", "Node 1", "sum",
                    NodeImportance.CORE, 10, 0);
            return Mono.just(new RoadmapGraph(null, List.of(), List.of(n1), List.of()));
        }
    }

    static final class FakeIngestContent implements IngestNodeContentUseCase {
        NodeContentImport captured;

        @Override
        public Mono<Integer> ingest(NodeContentImport command) {
            this.captured = command;
            return Mono.just(command.lessons().size());
        }
    }

    static final class FakeListLessons implements ListNodeLessonsUseCase {
        @Override
        public Flux<Lesson> list(dev.skillforge.contenu.domain.model.NodeId node) {
            return Flux.just(new Lesson(new LessonId(LESSON_UUID), node, "l1", "Leçon 1", 0));
        }
    }

    static final class FakeIngestQuiz implements IngestQuizUseCase {
        QuizImport captured;

        @Override
        public Mono<QuizId> ingest(QuizImport command) {
            this.captured = command;
            return Mono.just(new QuizId(command.id()));
        }
    }

    static final class FakeIngestChallenge implements IngestChallengeUseCase {
        ChallengeImport captured;

        @Override
        public Mono<ChallengeId> ingest(ChallengeImport command) {
            this.captured = command;
            return Mono.just(new ChallengeId(command.id()));
        }
    }

    static final class FakeImportScenario implements ImportScenarioUseCase {
        ScenarioDefinition captured;

        @Override
        public Mono<ScenarioRef> importScenario(ScenarioDefinition definition) {
            this.captured = definition;
            return Mono.just(new ScenarioRef(NODE_UUID, 1));
        }
    }

    static final class FakeIngestMastery implements IngestMasteryUseCase {
        MasteryImport captured;

        @Override
        public Mono<UUID> ingest(MasteryImport pivot) {
            this.captured = pivot;
            return Mono.just(pivot.nodeId());
        }
    }

    static final class FakeImportPractical implements ImportPracticalTaskUseCase {
        PracticalTaskImport captured;

        @Override
        public Mono<Void> importTask(PracticalTaskImport command) {
            this.captured = command;
            return Mono.empty();
        }
    }

    static final class FakeGetCertification implements GetCertificationUseCase {
        @Override
        public Mono<Certification> getByRoadmapSlug(String slug) {
            return Mono.just(new Certification(CERT_UUID, ROADMAP_UUID, "CODE", "MIXED", 60, 70.0,
                    List.of(new ExamDomain(DOMAIN_UUID, "D1", 1.0, 0))));
        }

        @Override
        public Mono<Certification> getById(UUID id) {
            return Mono.empty();
        }
    }

    static final class FakeGetQuiz implements GetQuizUseCase {
        @Override
        public Mono<Quiz> get(QuizId quiz) {
            Question q = new Question(new QuestionId(QUESTION_UUID), QuestionType.MCQ, "p ?", "just", 0, List.of());
            return Mono.just(new Quiz(quiz, "Quiz 1", "desc", List.of(q)));
        }
    }

    static final class FakeIngestExam implements IngestExamUseCase {
        ExamImport captured;

        @Override
        public Mono<ExamId> ingest(ExamImport command) {
            this.captured = command;
            return Mono.just(new ExamId(command.id()));
        }
    }
}
