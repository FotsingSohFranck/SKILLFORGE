package dev.skillforge.app.importing.application;

import dev.skillforge.app.importing.domain.BundleValidator;
import dev.skillforge.app.importing.domain.ImportParcoursUseCase;
import dev.skillforge.app.importing.domain.ImportReport;
import dev.skillforge.app.importing.domain.ImportReport.Entry;
import dev.skillforge.app.importing.domain.ParcoursBundle;
import dev.skillforge.app.importing.domain.ParcoursBundle.ChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.ExamDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.ExamItemDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.FinalChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.MasteryDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.NodeContentDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.PracticalDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuizDoc;
import dev.skillforge.catalogue.domain.model.Certification;
import dev.skillforge.catalogue.domain.port.in.GetCertificationUseCase;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.catalogue.domain.port.in.IngestRoadmapUseCase;
import dev.skillforge.challenge.domain.model.ScenarioDefinition;
import dev.skillforge.challenge.domain.port.in.ImportScenarioUseCase;
import dev.skillforge.contenu.domain.port.in.IngestNodeContentUseCase;
import dev.skillforge.contenu.domain.port.in.ListNodeLessonsUseCase;
import dev.skillforge.contenu.domain.port.in.NodeContentImport;
import dev.skillforge.evaluation.domain.model.Question;
import dev.skillforge.evaluation.domain.model.QuizId;
import dev.skillforge.evaluation.domain.port.in.ChallengeImport;
import dev.skillforge.evaluation.domain.port.in.ExamImport;
import dev.skillforge.evaluation.domain.port.in.IngestChallengeUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestExamUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestMasteryUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestQuizUseCase;
import dev.skillforge.evaluation.domain.port.in.GetQuizUseCase;
import dev.skillforge.evaluation.domain.port.in.MasteryImport;
import dev.skillforge.evaluation.domain.port.in.QuizImport;
import dev.skillforge.lab.domain.port.in.ImportPracticalTaskUseCase;
import dev.skillforge.lab.domain.port.in.PracticalTaskImport;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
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
 *   <li>import des défis de code ;</li>
 *   <li>import des Final Challenges, épreuves de maîtrise et épreuves pratiques (nœud résolu par slug) ;</li>
 *   <li>import des examens : certification + domaines résolus, items MCQ reliés à une question de quiz
 *       existante (quiz relu via {@code uuidv5} + index).</li>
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
    private final ImportScenarioUseCase importScenario;
    private final IngestMasteryUseCase ingestMastery;
    private final ImportPracticalTaskUseCase importPractical;
    private final GetCertificationUseCase getCertification;
    private final GetQuizUseCase getQuiz;
    private final IngestExamUseCase ingestExam;

    public ImportParcoursService(
            IngestRoadmapUseCase ingestRoadmap,
            GetRoadmapGraphUseCase getRoadmapGraph,
            IngestNodeContentUseCase ingestNodeContent,
            ListNodeLessonsUseCase listNodeLessons,
            IngestQuizUseCase ingestQuiz,
            IngestChallengeUseCase ingestChallenge,
            ImportScenarioUseCase importScenario,
            IngestMasteryUseCase ingestMastery,
            ImportPracticalTaskUseCase importPractical,
            GetCertificationUseCase getCertification,
            GetQuizUseCase getQuiz,
            IngestExamUseCase ingestExam) {
        this.ingestRoadmap = ingestRoadmap;
        this.getRoadmapGraph = getRoadmapGraph;
        this.ingestNodeContent = ingestNodeContent;
        this.listNodeLessons = listNodeLessons;
        this.ingestQuiz = ingestQuiz;
        this.ingestChallenge = ingestChallenge;
        this.importScenario = importScenario;
        this.ingestMastery = ingestMastery;
        this.importPractical = importPractical;
        this.getCertification = getCertification;
        this.getQuiz = getQuiz;
        this.ingestExam = ingestExam;
    }

    @Override
    public Mono<ImportReport> validate(ParcoursBundle bundle) {
        // Dry-run : validation pure, aucun appel aux use cases de persistance.
        return Mono.fromSupplier(() -> BundleValidator.validate(bundle));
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
                .thenMany(Flux.fromIterable(safe(bundle.finalChallenges()))
                        .concatMap(doc -> importFinalChallenge(doc, nodeIdBySlug, entries)))
                .thenMany(Flux.fromIterable(safe(bundle.masteryTests()))
                        .concatMap(doc -> importMastery(doc, nodeIdBySlug, entries)))
                .thenMany(Flux.fromIterable(safe(bundle.practicals()))
                        .concatMap(doc -> importPractical(doc, nodeIdBySlug, entries)))
                .thenMany(importExams(slug, safe(bundle.exams()), entries))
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

    private Mono<Void> importFinalChallenge(FinalChallengeDoc doc, Map<String, UUID> nodeIds, List<Entry> entries) {
        UUID nodeId = nodeIds.get(doc.nodeSlug());
        if (nodeId == null) {
            entries.add(Entry.error("final-challenge", doc.scenarioKey(),
                    "nœud « " + doc.nodeSlug() + " » absent du graphe"));
            return Mono.empty();
        }
        ScenarioDefinition def = new ScenarioDefinition(
                doc.scenarioKey(), nodeId, doc.title(), doc.objective(), doc.briefing(),
                doc.competencies(), doc.competencyWeights(), doc.passThreshold(), doc.renforceThreshold(),
                doc.initialNodeId(), doc.nodes(), doc.criticalConditions(), doc.mode(), doc.introConcept());
        return importScenario.importScenario(def)
                .then()
                .doOnSuccess(v -> entries.add(Entry.ok("final-challenge", doc.scenarioKey())))
                .onErrorResume(e -> {
                    entries.add(Entry.error("final-challenge", doc.scenarioKey(), message(e)));
                    return Mono.empty();
                });
    }

    private Mono<Void> importMastery(MasteryDoc doc, Map<String, UUID> nodeIds, List<Entry> entries) {
        UUID nodeId = nodeIds.get(doc.node());
        if (nodeId == null) {
            entries.add(Entry.error("mastery", doc.ref(), "nœud « " + doc.node() + " » absent du graphe"));
            return Mono.empty();
        }
        MasteryImport cmd = new MasteryImport(
                nodeId, doc.ref(), doc.title(), doc.objective(), doc.introConcept(), doc.passTarget(),
                doc.masteryPerCompetency(), doc.remediationBurst(), doc.maxWrong(),
                doc.competencies(), doc.questions());
        return ingestMastery.ingest(cmd)
                .then()
                .doOnSuccess(v -> entries.add(Entry.ok("mastery", doc.ref())))
                .onErrorResume(e -> {
                    entries.add(Entry.error("mastery", doc.ref(), message(e)));
                    return Mono.empty();
                });
    }

    private Mono<Void> importPractical(PracticalDoc doc, Map<String, UUID> nodeIds, List<Entry> entries) {
        UUID nodeId = nodeIds.get(doc.node());
        if (nodeId == null) {
            entries.add(Entry.error("practical", doc.node(), "nœud « " + doc.node() + " » absent du graphe"));
            return Mono.empty();
        }
        int timeout = (doc.timeoutSeconds() == null || doc.timeoutSeconds() <= 0) ? 900 : doc.timeoutSeconds();
        PracticalTaskImport cmd = new PracticalTaskImport(
                nodeId, doc.title(), doc.image(), doc.instructions(), doc.workspaceSeed(),
                doc.validationRef(), timeout, Boolean.TRUE.equals(doc.requiresPractical()), doc.expectedPath());
        return importPractical.importTask(cmd)
                .then()
                .doOnSuccess(v -> entries.add(Entry.ok("practical", doc.node())))
                .onErrorResume(e -> {
                    entries.add(Entry.error("practical", doc.node(), message(e)));
                    return Mono.empty();
                });
    }

    /** Examens : certification + domaines résolus une fois, items MCQ reliés aux questions de quiz. */
    private Flux<Void> importExams(String slug, List<ExamDoc> exams, List<Entry> entries) {
        if (exams.isEmpty()) {
            return Flux.empty();
        }
        Map<String, List<Question>> quizQuestionsCache = new ConcurrentHashMap<>();
        return getCertification.getByRoadmapSlug(slug)
                .flatMapMany(cert -> {
                    Map<String, UUID> domainIdByName = new HashMap<>();
                    cert.domains().forEach(d -> domainIdByName.put(d.name(), d.id()));
                    return Flux.fromIterable(exams)
                            .concatMap(exam -> importExam(slug, cert, domainIdByName, quizQuestionsCache, exam, entries));
                })
                .onErrorResume(e -> {
                    entries.add(Entry.error("exam", "(certification)", message(e)));
                    return Flux.empty();
                });
    }

    private Mono<Void> importExam(
            String slug, Certification cert, Map<String, UUID> domainIdByName,
            Map<String, List<Question>> quizCache, ExamDoc exam, List<Entry> entries) {
        return Flux.fromIterable(safe(exam.items()))
                .index()
                .concatMap(t -> resolveExamItem(slug, domainIdByName, quizCache, t.getT2(), t.getT1().intValue()))
                .collectList()
                .flatMap(items -> ingestExam.ingest(new ExamImport(
                        DeterministicUuids.examId(slug, exam.title()), cert.id(), exam.title(), exam.format(),
                        exam.durationMinutes(), exam.passingScore(), items)).then())
                .doOnSuccess(v -> entries.add(Entry.ok("exam", exam.title())))
                .onErrorResume(e -> {
                    entries.add(Entry.error("exam", exam.title(), message(e)));
                    return Mono.empty();
                });
    }

    private Mono<ExamImport.ItemImport> resolveExamItem(
            String slug, Map<String, UUID> domainIdByName,
            Map<String, List<Question>> quizCache, ExamItemDoc item, int fallbackPosition) {
        UUID examDomainId = domainIdByName.get(item.domain());
        if (examDomainId == null) {
            return Mono.error(new IllegalStateException("domaine « " + item.domain() + " » introuvable"));
        }
        int position = item.position() == null ? fallbackPosition : item.position();
        if ("MCQ".equals(item.kind())) {
            return questionsOf(slug, quizCache, item.quizRef()).flatMap(questions -> {
                int idx = item.questionIndex() == null ? -1 : item.questionIndex();
                if (idx < 0 || idx >= questions.size()) {
                    return Mono.error(new IllegalStateException(
                            "questionIndex " + item.questionIndex() + " introuvable dans le quiz « " + item.quizRef() + " »"));
                }
                Question q = questions.get(idx);
                return Mono.just(new ExamImport.ItemImport(
                        examDomainId, "MCQ", q.id().value(), null, null, item.points(), position));
            });
        }
        return Mono.just(new ExamImport.ItemImport(
                examDomainId, "TASK", null, item.prompt(), item.taskSolution(), item.points(), position));
    }

    private Mono<List<Question>> questionsOf(String slug, Map<String, List<Question>> cache, String quizRef) {
        List<Question> cached = cache.get(quizRef);
        if (cached != null) {
            return Mono.just(cached);
        }
        UUID quizId = DeterministicUuids.quizId(slug, quizRef);
        return getQuiz.get(new QuizId(quizId)).map(quiz -> {
            List<Question> sorted = new ArrayList<>(quiz.questions());
            sorted.sort(Comparator.comparingInt(Question::position));
            cache.put(quizRef, sorted);
            return sorted;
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
