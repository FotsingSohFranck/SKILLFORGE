package dev.skillforge.app.inventory.application;

import dev.skillforge.app.inventory.domain.GetParcoursInventoryUseCase;
import dev.skillforge.app.inventory.domain.InventoryReport;
import dev.skillforge.app.inventory.domain.InventoryReport.ExamSummary;
import dev.skillforge.app.inventory.domain.InventoryReport.NodeCoverage;
import dev.skillforge.app.inventory.domain.InventoryReport.Totals;
import dev.skillforge.catalogue.domain.model.Node;
import dev.skillforge.catalogue.domain.model.Roadmap;
import dev.skillforge.catalogue.domain.model.RoadmapKind;
import dev.skillforge.catalogue.domain.port.in.GetCertificationUseCase;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.challenge.domain.port.in.GetChallengeInventoryUseCase;
import dev.skillforge.evaluation.domain.model.EvaluationInventory.NodeEvalCount;
import dev.skillforge.evaluation.domain.port.in.GetEvaluationInventoryUseCase;
import dev.skillforge.lab.domain.port.in.GetLabInventoryUseCase;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Agrège l'inventaire des évaluations d'un parcours à partir du graphe (catalogue) et des comptes
 * de chaque contexte (evaluation, challenge, lab). Seul endroit autorisé à dépendre de plusieurs
 * contextes (couche d'assemblage). Lecture pure : aucune écriture.
 */
public class GetParcoursInventoryService implements GetParcoursInventoryUseCase {

    private final GetRoadmapGraphUseCase getRoadmapGraph;
    private final GetCertificationUseCase getCertification;
    private final GetEvaluationInventoryUseCase evaluation;
    private final GetChallengeInventoryUseCase challenge;
    private final GetLabInventoryUseCase lab;

    public GetParcoursInventoryService(
            GetRoadmapGraphUseCase getRoadmapGraph,
            GetCertificationUseCase getCertification,
            GetEvaluationInventoryUseCase evaluation,
            GetChallengeInventoryUseCase challenge,
            GetLabInventoryUseCase lab) {
        this.getRoadmapGraph = getRoadmapGraph;
        this.getCertification = getCertification;
        this.evaluation = evaluation;
        this.challenge = challenge;
        this.lab = lab;
    }

    @Override
    public Mono<InventoryReport> inventory(String slug) {
        return getRoadmapGraph.getBySlug(slug).flatMap(graph -> {
            Roadmap roadmap = graph.roadmap();
            boolean certification = roadmap.kind() == RoadmapKind.CERTIFICATION;
            List<Node> nodes = graph.nodes().stream()
                    .sorted(Comparator.comparingInt(Node::position))
                    .toList();
            List<UUID> ids = nodes.stream().map(n -> n.id().value()).toList();

            Mono<Map<UUID, NodeEvalCount>> evalMap = evaluation.countByNodes(ids)
                    .collectMap(NodeEvalCount::nodeId);
            Mono<Set<UUID>> fcNodes = challenge.nodesWithScenario(ids).collect(Collectors.toSet());
            Mono<Set<UUID>> practicalNodes = lab.nodesWithPractical(ids).collect(Collectors.toSet());

            Mono<List<ExamSummary>> exams = certification
                    ? getCertification.getByRoadmapSlug(slug)
                        .flatMapMany(c -> evaluation.examsByCertification(c.id()))
                        .map(e -> new ExamSummary(e.examId(), e.title(), e.questions()))
                        .collectList()
                    : Mono.just(List.<ExamSummary>of());

            return Mono.zip(evalMap, fcNodes, practicalNodes, exams)
                    .map(t -> build(slug, roadmap.title(), certification, nodes,
                            t.getT1(), t.getT2(), t.getT3(), t.getT4()));
        });
    }

    private static InventoryReport build(String slug, String title, boolean certification, List<Node> nodes,
            Map<UUID, NodeEvalCount> evalMap, Set<UUID> fcNodes, Set<UUID> practicalNodes,
            List<ExamSummary> exams) {
        List<NodeCoverage> coverage = new ArrayList<>(nodes.size());
        int quizzes = 0, quizQuestions = 0, masteryTests = 0, masteryCompetencies = 0, codeChallenges = 0;
        int finalChallenges = 0, practicals = 0, noQuiz = 0, noMastery = 0, noFc = 0;

        for (Node n : nodes) {
            UUID id = n.id().value();
            NodeEvalCount c = evalMap.getOrDefault(id, new NodeEvalCount(id, 0, 0, 0, 0, 0));
            boolean hasQuiz = c.quizzes() > 0;
            boolean hasMastery = c.masteryTests() > 0;
            boolean hasFc = fcNodes.contains(id);
            boolean hasPractical = practicalNodes.contains(id);

            coverage.add(new NodeCoverage(id, n.slug(), n.title(), n.position(),
                    c.quizzes(), c.quizQuestions(), c.masteryTests(), c.masteryCompetencies(),
                    c.codeChallenges(), hasQuiz, hasMastery, hasFc, hasPractical));

            quizzes += c.quizzes();
            quizQuestions += c.quizQuestions();
            masteryTests += c.masteryTests();
            masteryCompetencies += c.masteryCompetencies();
            codeChallenges += c.codeChallenges();
            if (hasFc) {
                finalChallenges++;
            }
            if (hasPractical) {
                practicals++;
            }
            if (!hasQuiz) {
                noQuiz++;
            }
            if (!hasMastery) {
                noMastery++;
            }
            if (!hasFc) {
                noFc++;
            }
        }

        int examQuestions = exams.stream().mapToInt(ExamSummary::questions).sum();
        Totals totals = new Totals(nodes.size(), quizzes, quizQuestions, masteryTests, masteryCompetencies,
                finalChallenges, practicals, codeChallenges, exams.size(), examQuestions,
                noQuiz, noMastery, noFc);
        return new InventoryReport(slug, title, certification, totals, coverage, exams);
    }
}
