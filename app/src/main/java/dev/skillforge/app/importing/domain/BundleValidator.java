package dev.skillforge.app.importing.domain;

import dev.skillforge.app.importing.domain.ImportReport.Entry;
import dev.skillforge.app.importing.domain.ParcoursBundle.ChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.ExamDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.ExamItemDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.FinalChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.LessonDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.MasteryDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.NodeContentDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.PracticalDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuizDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.SectionDoc;
import dev.skillforge.catalogue.domain.port.in.RoadmapImport;
import dev.skillforge.challenge.domain.model.Choice;
import dev.skillforge.challenge.domain.model.ScenarioNode;
import dev.skillforge.challenge.domain.model.TransitionRule;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.CompetencyImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.OptionImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.QuestionImport;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validateur <em>pur</em> d'un bundle de parcours (équivalent back de {@code content-pipeline/validate.mjs}).
 * Vérifie, sans aucune écriture en base ni dépendance Spring/R2DBC, la cohérence inter-ressources
 * (slugs de nœuds, refs de quiz, domaines d'examen, bornes des items MCQ, unicité), les graphes des
 * Final Challenges et des épreuves de maîtrise (poids = 100, seuils, atteignabilité, options), et
 * l'interdiction du tiret cadratin « — » dans les champs visibles de maîtrise.
 *
 * <p>Produit un {@link ImportReport} : une entrée {@code ok} par ressource valide, une entrée
 * {@code error} par problème détecté. Utilisé par le mode {@code dryRun} de l'orchestrateur.
 */
public final class BundleValidator {

    private static final String EM = "—"; // tiret cadratin « — » (tic d'IA), interdit en maîtrise

    private BundleValidator() {
    }

    public static ImportReport validate(ParcoursBundle bundle) {
        List<Entry> entries = new ArrayList<>();
        RoadmapImport rm = bundle == null ? null : bundle.roadmap();
        if (rm == null) {
            entries.add(Entry.error("roadmap", null, "roadmap absente du bundle"));
            return report(null, entries);
        }
        String slug = rm.slug();

        // --- Roadmap : cohérence interne (slugs, phases, domaines, arêtes, kind/certification). ---
        Set<String> nodeSlugs = new HashSet<>();
        for (RoadmapImport.Node n : nz(rm.nodes())) {
            nodeSlugs.add(n.slug());
        }
        Set<String> phaseTitles = new HashSet<>();
        for (RoadmapImport.Phase p : nz(rm.phases())) {
            phaseTitles.add(p.title());
        }
        Set<String> domainNames = new HashSet<>();
        if (rm.certification() != null) {
            for (RoadmapImport.ExamDomain d : nz(rm.certification().domains())) {
                domainNames.add(d.name());
            }
        }

        List<String> rmErrs = new ArrayList<>();
        for (String dupSlug : duplicates(map(nz(rm.nodes()), RoadmapImport.Node::slug))) {
            rmErrs.add("slug de nœud dupliqué : « " + dupSlug + " »");
        }
        for (String dupPhase : duplicates(map(nz(rm.phases()), RoadmapImport.Phase::title))) {
            rmErrs.add("titre de phase dupliqué : « " + dupPhase + " »");
        }
        for (RoadmapImport.Node n : nz(rm.nodes())) {
            if (n.phase() != null && !phaseTitles.contains(n.phase())) {
                rmErrs.add("nœud " + n.slug() + " : phase inconnue « " + n.phase() + " »");
            }
            for (RoadmapImport.NodeExamDomain ed : nz(n.examDomains())) {
                if (!domainNames.contains(ed.domain())) {
                    rmErrs.add("nœud " + n.slug() + " : domaine d'examen inconnu « " + ed.domain() + " »");
                }
            }
        }
        for (RoadmapImport.Edge e : nz(rm.edges())) {
            if (!nodeSlugs.contains(e.source())) {
                rmErrs.add("arête : source inconnue « " + e.source() + " »");
            }
            if (!nodeSlugs.contains(e.target())) {
                rmErrs.add("arête : cible inconnue « " + e.target() + " »");
            }
            if (e.source() != null && e.source().equals(e.target())) {
                rmErrs.add("arête : source == cible (" + e.source() + ")");
            }
        }
        boolean isCert = "CERTIFICATION".equals(rm.kind());
        if (isCert && rm.certification() == null) {
            rmErrs.add("kind=CERTIFICATION mais bloc certification absent");
        }
        if (!isCert && rm.certification() != null) {
            rmErrs.add("bloc certification présent mais kind ≠ CERTIFICATION");
        }
        emit(entries, "roadmap", slug, rmErrs);

        // --- Quiz : ref unique, nœud connu, ≥ 1 option correcte par question. ---
        Map<String, QuizDoc> quizByRef = new HashMap<>();
        Set<String> seenQuizRefs = new HashSet<>();
        for (QuizDoc quiz : nz(bundle.quizzes())) {
            List<String> errs = new ArrayList<>();
            if (quiz.ref() != null && !seenQuizRefs.add(quiz.ref())) {
                errs.add("ref de quiz dupliquée : " + quiz.ref());
            }
            quizByRef.put(quiz.ref(), quiz);
            if (!nodeSlugs.contains(quiz.node())) {
                errs.add("nœud inconnu « " + quiz.node() + " »");
            }
            int qi = 0;
            for (ParcoursBundle.QuestionDoc q : nz(quiz.questions())) {
                boolean hasCorrect = false;
                for (ParcoursBundle.OptionDoc o : nz(q.options())) {
                    if (Boolean.TRUE.equals(o.correct())) {
                        hasCorrect = true;
                        break;
                    }
                }
                if (!hasCorrect) {
                    errs.add("question #" + qi + " : aucune option correcte");
                }
                qi++;
            }
            emit(entries, "quiz", quiz.ref(), errs);
        }

        // --- Contenu de nœud : nœud connu, slugs de leçon uniques, positions de section uniques,
        //     sections QUIZ avec quizRef connu, sections CODE avec codeLanguage ; un seul par nœud. ---
        Set<String> seenContentNodes = new HashSet<>();
        for (NodeContentDoc content : nz(bundle.contents())) {
            List<String> errs = new ArrayList<>();
            if (!nodeSlugs.contains(content.node())) {
                errs.add("nœud inconnu « " + content.node() + " »");
            }
            if (content.node() != null && !seenContentNodes.add(content.node())) {
                errs.add("plusieurs fichiers de contenu pour le nœud « " + content.node() + " »");
            }
            for (String dupLesson : duplicates(map(nz(content.lessons()), LessonDoc::slug))) {
                errs.add("slug de leçon dupliqué : " + dupLesson);
            }
            for (LessonDoc lesson : nz(content.lessons())) {
                for (Integer dupPos : duplicates(map(nz(lesson.sections()), SectionDoc::position))) {
                    errs.add("leçon " + lesson.slug() + " : position de section dupliquée : " + dupPos);
                }
                for (SectionDoc sec : nz(lesson.sections())) {
                    if ("QUIZ".equals(sec.type())) {
                        if (sec.quizRef() == null) {
                            errs.add("leçon " + lesson.slug() + " : section QUIZ sans quizRef");
                        } else if (!quizByRef.containsKey(sec.quizRef())) {
                            errs.add("leçon " + lesson.slug() + " : quizRef inconnu « " + sec.quizRef() + " »");
                        }
                    }
                    if ("CODE".equals(sec.type()) && sec.codeLanguage() == null) {
                        errs.add("leçon " + lesson.slug() + " : section CODE sans codeLanguage");
                    }
                }
            }
            emit(entries, "content", content.node(), errs);
        }

        // --- Défis de code : nœud connu. ---
        for (ChallengeDoc ch : nz(bundle.challenges())) {
            List<String> errs = new ArrayList<>();
            if (!nodeSlugs.contains(ch.node())) {
                errs.add("nœud inconnu « " + ch.node() + " »");
            }
            emit(entries, "challenge", ch.title(), errs);
        }

        // --- Final Challenges : nœud connu, un seul par nœud, scenarioKey unique, graphe valide. ---
        Set<String> seenFcNodes = new HashSet<>();
        Set<String> seenFcKeys = new HashSet<>();
        for (FinalChallengeDoc fc : nz(bundle.finalChallenges())) {
            List<String> errs = new ArrayList<>();
            if (!nodeSlugs.contains(fc.nodeSlug())) {
                errs.add("nœud inconnu « " + fc.nodeSlug() + " »");
            }
            if (fc.nodeSlug() != null && !seenFcNodes.add(fc.nodeSlug())) {
                errs.add("plusieurs Final Challenges pour le nœud « " + fc.nodeSlug() + " »");
            }
            if (fc.scenarioKey() != null && !seenFcKeys.add(fc.scenarioKey())) {
                errs.add("scenarioKey de Final Challenge dupliquée : « " + fc.scenarioKey() + " »");
            }
            errs.addAll(validateFinalChallengeGraph(fc));
            emit(entries, "final-challenge", fc.scenarioKey(), errs);
        }

        // --- Épreuves de maîtrise : nœud connu, un seul par nœud, ref unique, graphe + tiret cadratin. ---
        Set<String> seenMasteryNodes = new HashSet<>();
        Set<String> seenMasteryRefs = new HashSet<>();
        for (MasteryDoc mt : nz(bundle.masteryTests())) {
            List<String> errs = new ArrayList<>();
            if (!nodeSlugs.contains(mt.node())) {
                errs.add("nœud inconnu « " + mt.node() + " »");
            }
            if (mt.node() != null && !seenMasteryNodes.add(mt.node())) {
                errs.add("plusieurs épreuves de maîtrise pour le nœud « " + mt.node() + " »");
            }
            if (mt.ref() != null && !seenMasteryRefs.add(mt.ref())) {
                errs.add("ref d'épreuve de maîtrise dupliquée : « " + mt.ref() + " »");
            }
            errs.addAll(validateMasteryGraph(mt));
            emit(entries, "mastery", mt.ref(), errs);
        }

        // --- Examens blancs : certification requise, positions uniques, domaines connus, items cohérents. ---
        for (ExamDoc exam : nz(bundle.exams())) {
            List<String> errs = new ArrayList<>();
            if (!isCert) {
                errs.add("examen présent mais le parcours n'est pas une CERTIFICATION");
            }
            for (Integer dupPos : duplicates(map(nz(exam.items()), ExamItemDoc::position))) {
                errs.add("position d'item dupliquée : " + dupPos);
            }
            for (ExamItemDoc it : nz(exam.items())) {
                if (!domainNames.contains(it.domain())) {
                    errs.add("item : domaine inconnu « " + it.domain() + " »");
                }
                if ("MCQ".equals(it.kind())) {
                    if (it.quizRef() == null || it.questionIndex() == null) {
                        errs.add("item MCQ : quizRef + questionIndex requis");
                    } else {
                        QuizDoc quiz = quizByRef.get(it.quizRef());
                        if (quiz == null) {
                            errs.add("item MCQ : quizRef inconnu « " + it.quizRef() + " »");
                        } else if (it.questionIndex() >= nz(quiz.questions()).size()) {
                            errs.add("item MCQ : questionIndex " + it.questionIndex()
                                    + " hors bornes (quiz " + it.quizRef() + ")");
                        }
                    }
                }
                if ("TASK".equals(it.kind()) && (it.prompt() == null || it.taskSolution() == null)) {
                    errs.add("item TASK : prompt + taskSolution requis");
                }
            }
            emit(entries, "exam", exam.title(), errs);
        }

        // --- Épreuves pratiques (lab) : nœud connu, une seule par nœud. ---
        Set<String> seenPracticalNodes = new HashSet<>();
        for (PracticalDoc pr : nz(bundle.practicals())) {
            List<String> errs = new ArrayList<>();
            if (!nodeSlugs.contains(pr.node())) {
                errs.add("nœud inconnu « " + pr.node() + " »");
            }
            if (pr.node() != null && !seenPracticalNodes.add(pr.node())) {
                errs.add("plusieurs épreuves pratiques pour le nœud « " + pr.node() + " »");
            }
            emit(entries, "practical", pr.node(), errs);
        }

        return report(slug, entries);
    }

    /**
     * Graphe d'un Final Challenge (miroir de {@code validateFinalChallengeGraph} du pipeline) :
     * pondérations (somme = 100, compétences connues), seuils, intégrité du graphe et atteignabilité.
     */
    static List<String> validateFinalChallengeGraph(FinalChallengeDoc d) {
        List<String> errs = new ArrayList<>();
        Set<String> comps = new HashSet<>(nz(d.competencies()));

        Map<String, Integer> weights = d.competencyWeights() == null ? Map.of() : d.competencyWeights();
        int sum = 0;
        for (Map.Entry<String, Integer> w : weights.entrySet()) {
            if (!comps.contains(w.getKey())) {
                errs.add("pondération pour une compétence inconnue : « " + w.getKey() + " »");
            }
            if (w.getValue() == null || w.getValue() <= 0) {
                errs.add("pondération invalide (> 0) pour « " + w.getKey() + " »");
            } else {
                sum += w.getValue();
            }
        }
        for (String c : comps) {
            if (!weights.containsKey(c)) {
                errs.add("pondération manquante pour « " + c + " »");
            }
        }
        if (sum != 100) {
            errs.add("la somme des pondérations doit valoir 100 (actuelle : " + sum + ")");
        }

        int r = d.renforceThreshold();
        int p = d.passThreshold();
        if (!(r > 0 && r < p && p <= 100)) {
            errs.add("seuils invalides : attendu 0 < renforceThreshold < passThreshold <= 100 (reçu r="
                    + r + ", p=" + p + ")");
        }

        List<ScenarioNode> nodes = nz(d.nodes());
        Set<String> ids = new HashSet<>();
        for (ScenarioNode n : nodes) {
            if (!ids.add(n.id())) {
                errs.add("identifiant de nœud en double : « " + n.id() + " »");
            }
        }
        if (!ids.contains(d.initialNodeId())) {
            errs.add("initialNodeId « " + d.initialNodeId() + " » ne référence aucun nœud");
        }
        if (nodes.stream().noneMatch(ScenarioNode::terminal)) {
            errs.add("au moins un nœud terminal est requis");
        }

        for (ScenarioNode n : nodes) {
            for (String c : nz(n.competencies())) {
                if (!comps.contains(c)) {
                    errs.add("nœud " + n.id() + " : compétence inconnue « " + c + " »");
                }
            }
            if (!n.terminal()) {
                if (n.interactionType() == null) {
                    errs.add("nœud " + n.id() + " : interactionType requis (non terminal)");
                }
                if (nz(n.choices()).isEmpty()) {
                    errs.add("nœud " + n.id() + " : au moins un choix requis (non terminal)");
                }
                if (nz(n.transitions()).isEmpty()) {
                    errs.add("nœud " + n.id() + " : au moins une transition requise (non terminal)");
                }
            }
            Set<String> choiceIds = new HashSet<>();
            for (Choice ch : nz(n.choices())) {
                if (!choiceIds.add(ch.id())) {
                    errs.add("nœud " + n.id() + " : identifiant de choix en double « " + ch.id() + " »");
                }
                Map<String, Integer> scores = ch.competencyScores();
                if (scores != null) {
                    for (String c : scores.keySet()) {
                        if (!comps.contains(c)) {
                            errs.add("nœud " + n.id() + ", choix " + ch.id()
                                    + " : score pour compétence inconnue « " + c + " »");
                        }
                    }
                }
            }
            for (TransitionRule t : nz(n.transitions())) {
                if (!ids.contains(t.nextNodeId())) {
                    errs.add("nœud " + n.id() + " : transition vers un nœud inexistant « " + t.nextNodeId() + " »");
                }
            }
        }

        // Atteignabilité BFS depuis le nœud initial.
        if (ids.contains(d.initialNodeId())) {
            Map<String, ScenarioNode> byId = new HashMap<>();
            for (ScenarioNode n : nodes) {
                byId.put(n.id(), n);
            }
            Set<String> reachable = new HashSet<>();
            reachable.add(d.initialNodeId());
            Deque<String> queue = new ArrayDeque<>();
            queue.add(d.initialNodeId());
            boolean reachesTerminal = false;
            while (!queue.isEmpty()) {
                ScenarioNode n = byId.get(queue.poll());
                if (n == null) {
                    continue;
                }
                if (n.terminal()) {
                    reachesTerminal = true;
                }
                for (TransitionRule t : nz(n.transitions())) {
                    if (ids.contains(t.nextNodeId()) && reachable.add(t.nextNodeId())) {
                        queue.add(t.nextNodeId());
                    }
                }
            }
            if (!reachesTerminal) {
                errs.add("aucun nœud terminal atteignable depuis le nœud initial");
            }
            for (ScenarioNode n : nodes) {
                if (!reachable.contains(n.id())) {
                    errs.add("nœud inatteignable depuis l'initial : « " + n.id() + " »");
                }
            }
        }
        return errs;
    }

    /**
     * Contrôles métier d'une épreuve de maîtrise (miroir de {@code validateMasteryGraph}) :
     * poids = 100, questions rattachées à une compétence déclarée, options cohérentes, couverture,
     * banque suffisante, et interdiction du tiret cadratin « — » dans les textes visibles.
     */
    static List<String> validateMasteryGraph(MasteryDoc d) {
        List<String> errs = new ArrayList<>();
        List<CompetencyImport> comps = nz(d.competencies());
        List<String> keys = map(comps, CompetencyImport::key);
        for (String k : duplicates(keys)) {
            errs.add("clé de compétence dupliquée : « " + k + " »");
        }
        int sum = 0;
        for (CompetencyImport c : comps) {
            sum += c.weight() == null ? 0 : c.weight();
        }
        if (sum != 100) {
            errs.add("la somme des poids de compétences doit valoir 100 (actuel : " + sum + ")");
        }
        Set<String> keySet = new HashSet<>(keys);
        Set<String> covered = new HashSet<>();
        List<QuestionImport> questions = nz(d.questions());
        for (int i = 0; i < questions.size(); i++) {
            QuestionImport q = questions.get(i);
            String at = "question #" + i;
            if (!keySet.contains(q.competency())) {
                errs.add(at + " : compétence inconnue « " + q.competency() + " »");
            } else {
                covered.add(q.competency());
            }
            long correct = nz(q.options()).stream().filter(o -> Boolean.TRUE.equals(o.correct())).count();
            if (correct < 1) {
                errs.add(at + " : aucune option correcte");
            }
            if (!"MULTI".equals(q.type()) && !"ORDERING".equals(q.type()) && correct > 1) {
                errs.add(at + " : type " + q.type() + " mais " + correct
                        + " options correctes (une seule attendue)");
            }
        }
        for (String k : keySet) {
            if (!covered.contains(k)) {
                errs.add("compétence « " + k + " » sans aucune question");
            }
        }
        int passTarget = d.passTarget() == null ? 0 : d.passTarget();
        if (questions.size() < passTarget) {
            errs.add("banque trop petite : " + questions.size()
                    + " questions pour un passTarget de " + passTarget);
        }

        // SF-95e : au moins `masteryPerCompetency` questions par (compétence, palier de difficulté),
        // sinon le moteur adaptatif doit recycler les mêmes questions (répétition). Seuil = valeur du
        // pivot si fournie, sinon le défaut admin (MasteryDefaults.FALLBACK).
        int perComp = d.masteryPerCompetency() == null
                ? dev.skillforge.evaluation.domain.mastery.MasteryDefaults.FALLBACK.masteryPerCompetency()
                : d.masteryPerCompetency();
        Map<String, Integer> perTier = new HashMap<>();
        for (QuestionImport q : questions) {
            if (!keySet.contains(q.competency())) {
                continue;
            }
            int diff = q.difficulty() == null ? 1 : q.difficulty();
            perTier.merge(q.competency() + " / palier " + diff, 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> e : perTier.entrySet()) {
            if (e.getValue() < perComp) {
                errs.add("« " + e.getKey() + " » : " + e.getValue()
                        + " question(s) pour un minimum de " + perComp + " (maîtrise par palier)");
            }
        }

        // Tiret cadratin « — » interdit dans tout texte visible de maîtrise.
        List<String> flagged = new ArrayList<>();
        scan(flagged, d.title(), "title");
        scan(flagged, d.objective(), "objective");
        for (int i = 0; i < comps.size(); i++) {
            scan(flagged, comps.get(i).label(), "competencies[" + i + "].label");
        }
        for (int i = 0; i < questions.size(); i++) {
            QuestionImport q = questions.get(i);
            scan(flagged, q.prompt(), "question #" + i + ".prompt");
            scan(flagged, q.justification(), "question #" + i + ".justification");
            scan(flagged, q.remediation(), "question #" + i + ".remediation");
            scan(flagged, q.subtheme(), "question #" + i + ".subtheme");
            List<OptionImport> opts = q.options();
            for (int j = 0; j < nz(opts).size(); j++) {
                scan(flagged, opts.get(j).label(), "question #" + i + ".options[" + j + "].label");
            }
        }
        if (!flagged.isEmpty()) {
            String sample = String.join(", ", flagged.subList(0, Math.min(5, flagged.size())));
            errs.add("tiret cadratin « — » interdit (" + flagged.size() + " occurrence(s)) : "
                    + sample + (flagged.size() > 5 ? "…" : ""));
        }
        return errs;
    }

    // --- Helpers. ---

    private static void scan(List<String> flagged, String value, String where) {
        if (value != null && value.contains(EM)) {
            flagged.add(where);
        }
    }

    private static void emit(List<Entry> entries, String type, String ref, List<String> errs) {
        if (errs.isEmpty()) {
            entries.add(Entry.ok(type, ref));
        } else {
            for (String m : errs) {
                entries.add(Entry.error(type, ref, m));
            }
        }
    }

    private static ImportReport report(String slug, List<Entry> entries) {
        int ok = 0;
        int failed = 0;
        for (Entry e : entries) {
            if (e.isError()) {
                failed++;
            } else {
                ok++;
            }
        }
        return new ImportReport(slug, ok, failed, entries);
    }

    private static <T> List<T> nz(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static <T, R> List<R> map(List<T> list, java.util.function.Function<T, R> f) {
        List<R> out = new ArrayList<>(list.size());
        for (T t : list) {
            out.add(f.apply(t));
        }
        return out;
    }

    /** Valeurs apparaissant plus d'une fois (null ignoré). */
    private static <T> List<T> duplicates(List<T> values) {
        Set<T> seen = new HashSet<>();
        List<T> dups = new ArrayList<>();
        Set<T> added = new HashSet<>();
        for (T v : values) {
            if (v == null) {
                continue;
            }
            if (!seen.add(v) && added.add(v)) {
                dups.add(v);
            }
        }
        return dups;
    }
}
