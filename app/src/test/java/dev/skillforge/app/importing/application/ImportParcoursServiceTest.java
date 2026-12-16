package dev.skillforge.app.importing.application;

import dev.skillforge.app.importing.domain.ImportReport;
import dev.skillforge.app.importing.domain.ParcoursBundle;
import dev.skillforge.app.importing.domain.ParcoursBundle.ChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.LessonDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.NodeContentDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.OptionDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuestionDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuizDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.SectionDoc;
import dev.skillforge.catalogue.domain.model.Node;
import dev.skillforge.catalogue.domain.model.NodeImportance;
import dev.skillforge.catalogue.domain.model.RoadmapGraph;
import dev.skillforge.catalogue.domain.model.RoadmapId;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.catalogue.domain.port.in.IngestRoadmapUseCase;
import dev.skillforge.catalogue.domain.port.in.RoadmapImport;
import dev.skillforge.contenu.domain.model.Lesson;
import dev.skillforge.contenu.domain.model.LessonId;
import dev.skillforge.contenu.domain.port.in.IngestNodeContentUseCase;
import dev.skillforge.contenu.domain.port.in.ListNodeLessonsUseCase;
import dev.skillforge.contenu.domain.port.in.NodeContentImport;
import dev.skillforge.evaluation.domain.model.ChallengeId;
import dev.skillforge.evaluation.domain.model.QuizId;
import dev.skillforge.evaluation.domain.port.in.ChallengeImport;
import dev.skillforge.evaluation.domain.port.in.IngestChallengeUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestQuizUseCase;
import dev.skillforge.evaluation.domain.port.in.QuizImport;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportParcoursServiceTest {

    private static final UUID NODE_UUID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID LESSON_UUID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID ROADMAP_UUID = UUID.fromString("33333333-3333-4333-8333-333333333333");

    private final FakeIngestRoadmap ingestRoadmap = new FakeIngestRoadmap();
    private final FakeGetGraph getGraph = new FakeGetGraph();
    private final FakeIngestContent ingestContent = new FakeIngestContent();
    private final FakeListLessons listLessons = new FakeListLessons();
    private final FakeIngestQuiz ingestQuiz = new FakeIngestQuiz();
    private final FakeIngestChallenge ingestChallenge = new FakeIngestChallenge();

    private ImportParcoursService service() {
        return new ImportParcoursService(
                ingestRoadmap, getGraph, ingestContent, listLessons, ingestQuiz, ingestChallenge);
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
                        List.of("kp"), "java")));
    }

    @Test
    void import_complet_resout_les_refs_et_rapporte_les_succes() {
        ImportReport report = service().importParcours(bundle("n1")).block();

        assertEquals(4, report.imported()); // roadmap + content + quiz + challenge
        assertEquals(0, report.failed());
        assertEquals("docker", report.slug());

        // Parité clé : l'id du quiz importé == l'id injecté dans la section de contenu qui le référence.
        UUID expectedQuizId = DeterministicUuids.quizId("docker", "r1");
        assertEquals(expectedQuizId, ingestQuiz.captured.id());
        UUID sectionQuizId = ingestContent.captured.lessons().get(0).sections().get(0).quizId();
        assertEquals(expectedQuizId, sectionQuizId);

        // Résolution slug -> UUID.
        assertEquals(NODE_UUID, ingestQuiz.captured.nodeId());
        assertEquals(LESSON_UUID, ingestQuiz.captured.lessonId());
        assertEquals(DeterministicUuids.challengeId("docker", "n1", "Défi 1"), ingestChallenge.captured.id());
        assertEquals(NODE_UUID, ingestChallenge.captured.nodeId());
        assertEquals(LESSON_UUID, ingestChallenge.captured.lessonId());
    }

    @Test
    void noeud_absent_du_graphe_consigne_une_erreur_et_continue() {
        ImportReport report = service().importParcours(bundle("fantome")).block();

        assertNull(ingestContent.captured, "le contenu d'un nœud introuvable ne doit pas être importé");
        assertTrue(report.entries().stream()
                .anyMatch(e -> "content".equals(e.type()) && e.isError()));
        // La roadmap et les ressources sans dépendance au contenu passent quand même.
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
        assertNull(ingestQuiz.captured);
        assertNull(ingestChallenge.captured);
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
}
