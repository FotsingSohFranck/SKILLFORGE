package dev.skillforge.app.importing.application;

import dev.skillforge.app.importing.domain.ImportParcoursUseCase;
import dev.skillforge.app.importing.domain.ImportReport;
import dev.skillforge.app.importing.domain.ImportReport.Entry;
import dev.skillforge.app.importing.domain.ParcoursBundle;
import dev.skillforge.app.importing.domain.ParcoursBundle.ChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.NodeContentDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuizDoc;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.catalogue.domain.port.in.IngestRoadmapUseCase;
import dev.skillforge.contenu.domain.port.in.IngestNodeContentUseCase;
import dev.skillforge.contenu.domain.port.in.ListNodeLessonsUseCase;
import dev.skillforge.contenu.domain.port.in.NodeContentImport;
import dev.skillforge.evaluation.domain.port.in.ChallengeImport;
import dev.skillforge.evaluation.domain.port.in.IngestChallengeUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestQuizUseCase;
import dev.skillforge.evaluation.domain.port.in.QuizImport;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/**
 * Orchestrateur d'import d'un parcours (couche d'assemblage, seul endroit autorisé à dépendre de
 * plusieurs contextes). Reproduit la séquence de résolution du pipeline Node ({@code ingest.mjs})
 * en appelant directement, en in-process et de façon réactive, les use cases d'import de chaque
 * contexte :
 *
 * <ol>
 *   <li>import de la roadmap, puis lecture du graphe pour résoudre {@code slug de nœud → UUID} ;</li>
 *   <li>import du contenu de chaque nœud, puis lecture des leçons pour résoudre {@code slug → UUID} ;</li>
 *   <li>import des quiz (id déterministe = {@code uuidv5(quiz:slug:ref)}, cohérent avec les sections) ;</li>
 *   <li>import des défis de code.</li>
 * </ol>
 *
 * <p>Tolérant aux pannes par ressource : une erreur sur une ressource est consignée dans le rapport
 * et n'interrompt pas les suivantes. Seule une roadmap en échec interrompt l'import (le graphe,
 * prérequis de toute résolution, serait indisponible).
 */
public class ImportParcoursService implements ImportParcoursUseCase {

    private final IngestRoadmapUseCase ingestRoadmap;
    private final GetRoadmapGraphUseCase getRoadmapGraph;
    private final IngestNodeContentUseCase ingestNodeContent;
    private final ListNodeLessonsUseCase listNodeLessons;
    private final IngestQuizUseCase ingestQuiz;
    private final IngestChallengeUseCase ingestChallenge;

    public ImportParcoursService(
            IngestRoadmapUseCase ingestRoadmap,
            GetRoadmapGraphUseCase getRoadmapGraph,
            IngestNodeContentUseCase ingestNodeContent,
            ListNodeLessonsUseCase listNodeLessons,
            IngestQuizUseCase ingestQuiz,
            IngestChallengeUseCase ingestChallenge) {
        this.ingestRoadmap = ingestRoadmap;
        this.getRoadmapGraph = getRoadmapGraph;
        this.ingestNodeContent = ingestNodeContent;
        this.listNodeLessons = listNodeLessons;
        this.ingestQuiz = ingestQuiz;
        this.ingestChallenge = ingestChallenge;
    }

    @Override
    public Mono<ImportReport> importParcours(ParcoursBundle bundle) {
        if (bundle == null || bundle.roadmap() == null || bundle.roadmap().slug() == null) {
            return Mono.just(new ImportReport(
                    null, 0, 1, List.of(Entry.error("roadmap", null, "roadmap absente du bundle"))));
        }
        String slug = bundle.roadmap().slug();
        List<Entry> entries = Collections.synchronizedList(new ArrayList<>());
        Map<String, UUID> nodeIdBySlug = new ConcurrentHashMap<>();
        Map<String, UUID> lessonIdByKey = new ConcurrentHashMap<>();

        Mono<Void> roadmapStep = ingestRoadmap.ingest(bundle.roadmap())
                .doOnNext(id -> entries.add(Entry.ok("roadmap", slug)))
                .then(getRoadmapGraph.getBySlug(slug)
                        .doOnNext(graph -> graph.nodes()
                                .forEach(n -> nodeIdBySlug.put(n.slug(), n.id().value())))
                        .then())
                .onErrorResume(e -> {
                    entries.add(Entry.error("roadmap", slug, message(e)));
                    return Mono.error(new AbortImport());
                });

        return roadmapStep
                .thenMany(Flux.fromIterable(safe(bundle.contents()))
                        .concatMap(doc -> importContent(slug, doc, nodeIdBySlug, lessonIdByKey, entries)))
                .thenMany(Flux.fromIterable(safe(bundle.quizzes()))
                        .concatMap(doc -> importQuiz(slug, doc, nodeIdBySlug, lessonIdByKey, entries)))
                .thenMany(Flux.fromIterable(safe(bundle.challenges()))
                        .concatMap(doc -> importChallenge(slug, doc, nodeIdBySlug, lessonIdByKey, entries)))
                .then(Mono.fromSupplier(() -> report(slug, entries)))
                .onErrorResume(AbortImport.class, e -> Mono.just(report(slug, entries)));
    }

    private Mono<Void> importContent(
            String slug, NodeContentDoc doc,
            Map<String, UUID> nodeIds, Map<String, UUID> lessonIds, List<Entry> entries) {
        UUID nodeId = nodeIds.get(doc.node());
        if (nodeId == null) {
            entries.add(Entry.error("content", doc.node(), "nœud « " + doc.node() + " » absent du graphe"));
            return Mono.empty();
        }
        NodeContentImport cmd = new NodeContentImport(
                new dev.skillforge.contenu.domain.model.NodeId(nodeId),
                mapIndexed(doc.lessons(), (l, li) -> new NodeContentImport.LessonImport(
                        l.slug(), l.title(), l.position() == null ? li : l.position(),
                        mapIndexed(l.sections(), (s, si) -> new NodeContentImport.SectionImport(
                                s.type(), s.position() == null ? si : s.position(), s.title(), s.body(),
                                s.codeLanguage(), s.diagramFormat(), s.solution(),
                                s.quizRef() == null ? null : DeterministicUuids.quizId(slug, s.quizRef()))))));
        return ingestNodeContent.ingest(cmd)
                .thenMany(listNodeLessons.list(new dev.skillforge.contenu.domain.model.NodeId(nodeId))
                        .doOnNext(lesson -> lessonIds.put(doc.node() + "/" + lesson.slug(), lesson.id().value())))
                .then()
                .doOnSuccess(v -> entries.add(Entry.ok("content", doc.node())))
                .onErrorResume(e -> {
                    entries.add(Entry.error("content", doc.node(), message(e)));
                    return Mono.empty();
                });
    }

    private Mono<Void> importQuiz(
            String slug, QuizDoc doc,
            Map<String, UUID> nodeIds, Map<String, UUID> lessonIds, List<Entry> entries) {
        UUID id = DeterministicUuids.quizId(slug, doc.ref());
        QuizImport cmd = new QuizImport(
                id,
                resolveNode(doc.node(), nodeIds),
                resolveLesson(doc.node(), doc.lesson(), lessonIds),
                doc.title(),
                doc.description(),
                mapIndexed(doc.questions(), (q, qi) -> new QuizImport.QuestionImport(
                        q.type(), q.prompt(), q.justification(), q.position() == null ? qi : q.position(),
                        mapIndexed(q.options(), (o, oi) -> new QuizImport.OptionImport(
                                o.label(), o.correct() != null && o.correct(),
                                o.position() == null ? oi : o.position())))));
        return ingestQuiz.ingest(cmd)
                .then()
                .doOnSuccess(v -> entries.add(Entry.ok("quiz", doc.ref())))
                .onErrorResume(e -> {
                    entries.add(Entry.error("quiz", doc.ref(), message(e)));
                    return Mono.empty();
                });
    }

    private Mono<Void> importChallenge(
            String slug, ChallengeDoc doc,
            Map<String, UUID> nodeIds, Map<String, UUID> lessonIds, List<Entry> entries) {
        UUID id = DeterministicUuids.challengeId(slug, doc.node(), doc.title());
        ChallengeImport cmd = new ChallengeImport(
                id,
                resolveNode(doc.node(), nodeIds),
                resolveLesson(doc.node(), doc.lesson(), lessonIds),
                doc.title(),
                doc.statement(),
                doc.skeleton(),
                doc.solution(),
                doc.keyPoints(),
                doc.language());
        return ingestChallenge.ingest(cmd)
                .then()
                .doOnSuccess(v -> entries.add(Entry.ok("challenge", doc.title())))
                .onErrorResume(e -> {
                    entries.add(Entry.error("challenge", doc.title(), message(e)));
                    return Mono.empty();
                });
    }

    /** Résolution souple du nœud (comme {@code ingest.mjs} : {@code null} toléré, pas une erreur). */
    private static UUID resolveNode(String node, Map<String, UUID> nodeIds) {
        return node == null ? null : nodeIds.get(node);
    }

    private static UUID resolveLesson(String node, String lesson, Map<String, UUID> lessonIds) {
        return (node == null || lesson == null) ? null : lessonIds.get(node + "/" + lesson);
    }

    private ImportReport report(String slug, List<Entry> entries) {
        List<Entry> snapshot = List.copyOf(entries);
        int failed = (int) snapshot.stream().filter(Entry::isError).count();
        return new ImportReport(slug, snapshot.size() - failed, failed, snapshot);
    }

    private static <T, R> List<R> mapIndexed(List<T> list, BiFunction<T, Integer, R> fn) {
        List<T> src = safe(list);
        List<R> out = new ArrayList<>(src.size());
        for (int i = 0; i < src.size(); i++) {
            out.add(fn.apply(src.get(i), i));
        }
        return out;
    }

    private static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static String message(Throwable e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    /** Signal interne : la roadmap a échoué, on arrête et renvoie le rapport en l'état. */
    private static final class AbortImport extends RuntimeException {
        AbortImport() {
            super(null, null, false, false);
        }
    }
}
