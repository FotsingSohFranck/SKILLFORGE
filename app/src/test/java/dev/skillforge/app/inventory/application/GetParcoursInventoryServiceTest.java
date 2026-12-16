package dev.skillforge.app.inventory.application;

import dev.skillforge.app.inventory.domain.InventoryReport;
import dev.skillforge.catalogue.domain.model.Certification;
import dev.skillforge.catalogue.domain.model.Node;
import dev.skillforge.catalogue.domain.model.NodeId;
import dev.skillforge.catalogue.domain.model.NodeImportance;
import dev.skillforge.catalogue.domain.model.Roadmap;
import dev.skillforge.catalogue.domain.model.RoadmapGraph;
import dev.skillforge.catalogue.domain.model.RoadmapId;
import dev.skillforge.catalogue.domain.model.RoadmapKind;
import dev.skillforge.catalogue.domain.port.in.GetCertificationUseCase;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.evaluation.domain.model.EvaluationInventory.ExamInventory;
import dev.skillforge.evaluation.domain.model.EvaluationInventory.NodeEvalCount;
import dev.skillforge.evaluation.domain.port.in.GetEvaluationInventoryUseCase;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetParcoursInventoryServiceTest {

    private static final UUID N1 = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID N2 = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID CERT = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID RID = UUID.fromString("44444444-4444-4444-8444-444444444444");

    private static Node node(UUID id, String slug, int position) {
        return new Node(new NodeId(id), new RoadmapId(RID), null, slug, "Titre " + slug, null,
                NodeImportance.CORE, 10, position);
    }

    private static RoadmapGraph graph(String slug, String title, RoadmapKind kind, Node... nodes) {
        Roadmap rm = new Roadmap(new RoadmapId(RID), slug, title, null, kind, 0);
        return new RoadmapGraph(rm, List.of(), List.of(nodes), List.of());
    }

    private GetRoadmapGraphUseCase graphUseCase(RoadmapGraph g) {
        return slug -> g == null ? Mono.empty() : Mono.just(g);
    }

    private GetEvaluationInventoryUseCase eval(List<NodeEvalCount> counts, List<ExamInventory> exams) {
        return new GetEvaluationInventoryUseCase() {
            @Override
            public Flux<NodeEvalCount> countByNodes(Collection<UUID> nodeIds) {
                return Flux.fromIterable(counts);
            }

            @Override
            public Flux<ExamInventory> examsByCertification(UUID certificationId) {
                return Flux.fromIterable(exams);
            }
        };
    }

    @Test
    void agrege_les_comptes_et_la_couverture() {
        RoadmapGraph g = graph("docker", "Docker", RoadmapKind.TRACK, node(N2, "n2", 1), node(N1, "n1", 0));
        GetParcoursInventoryService service = new GetParcoursInventoryService(
                graphUseCase(g),
                slugNoCert(),
                eval(List.of(new NodeEvalCount(N1, 1, 3, 1, 4, 2)), List.of()),
                nodeIds -> Flux.just(N1),   // N1 a un Final Challenge
                nodeIds -> Flux.empty());   // aucune pratique

        InventoryReport r = service.inventory("docker").block();

        assertEquals("docker", r.slug());
        assertEquals("Docker", r.title());
        assertFalse(r.certification());
        // Totaux.
        assertEquals(2, r.totals().nodes());
        assertEquals(1, r.totals().quizzes());
        assertEquals(3, r.totals().quizQuestions());
        assertEquals(1, r.totals().masteryTests());
        assertEquals(4, r.totals().masteryCompetencies());
        assertEquals(2, r.totals().codeChallenges());
        assertEquals(1, r.totals().finalChallenges());
        assertEquals(0, r.totals().practicals());
        // Manques : seul n2 est dépourvu de quiz/maîtrise/FC.
        assertEquals(1, r.totals().nodesWithoutQuiz());
        assertEquals(1, r.totals().nodesWithoutMastery());
        assertEquals(1, r.totals().nodesWithoutFinalChallenge());
        // Tri par position : n1 (0) avant n2 (1).
        assertEquals("n1", r.nodes().get(0).slug());
        assertTrue(r.nodes().get(0).hasQuiz());
        assertTrue(r.nodes().get(0).hasMastery());
        assertTrue(r.nodes().get(0).hasFinalChallenge());
        assertFalse(r.nodes().get(1).hasQuiz());
        assertTrue(r.exams().isEmpty());
    }

    @Test
    void certification_remonte_les_examens() {
        RoadmapGraph g = graph("kcna", "KCNA", RoadmapKind.CERTIFICATION, node(N1, "n1", 0));
        GetParcoursInventoryService service = new GetParcoursInventoryService(
                graphUseCase(g),
                slugWithCert(),
                eval(List.of(), List.of(new ExamInventory(UUID.randomUUID(), "Examen blanc", 6))),
                nodeIds -> Flux.empty(),
                nodeIds -> Flux.empty());

        InventoryReport r = service.inventory("kcna").block();

        assertTrue(r.certification());
        assertEquals(1, r.totals().exams());
        assertEquals(6, r.totals().examQuestions());
        assertEquals("Examen blanc", r.exams().get(0).title());
    }

    @Test
    void parcours_introuvable_renvoie_vide() {
        GetParcoursInventoryService service = new GetParcoursInventoryService(
                graphUseCase(null), slugNoCert(),
                eval(List.of(), List.of()),
                nodeIds -> Flux.empty(), nodeIds -> Flux.empty());

        assertNull(service.inventory("absent").block());
    }

    private GetCertificationUseCase slugNoCert() {
        return new GetCertificationUseCase() {
            @Override
            public Mono<Certification> getByRoadmapSlug(String slug) {
                return Mono.empty();
            }

            @Override
            public Mono<Certification> getById(UUID id) {
                return Mono.empty();
            }
        };
    }

    private GetCertificationUseCase slugWithCert() {
        Certification cert = new Certification(CERT, RID, "KCNA", "MIXED", 90, 75.0, List.of());
        return new GetCertificationUseCase() {
            @Override
            public Mono<Certification> getByRoadmapSlug(String slug) {
                return Mono.just(cert);
            }

            @Override
            public Mono<Certification> getById(UUID id) {
                return Mono.just(cert);
            }
        };
    }
}
