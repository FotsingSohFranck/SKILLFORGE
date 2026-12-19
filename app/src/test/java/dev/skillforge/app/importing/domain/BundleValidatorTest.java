package dev.skillforge.app.importing.domain;

import dev.skillforge.app.importing.domain.ImportReport.Entry;
import dev.skillforge.app.importing.domain.ParcoursBundle.FinalChallengeDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.LessonDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.MasteryDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.NodeContentDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.OptionDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuestionDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.QuizDoc;
import dev.skillforge.app.importing.domain.ParcoursBundle.SectionDoc;
import dev.skillforge.catalogue.domain.port.in.RoadmapImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.CompetencyImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.OptionImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.QuestionImport;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests du validateur pur de bundle (dry-run). Miroir des règles de {@code validate.mjs}. */
class BundleValidatorTest {

    private static RoadmapImport roadmap(String kind, RoadmapImport.Certification cert, String... nodeSlugs) {
        List<RoadmapImport.Node> nodes = java.util.Arrays.stream(nodeSlugs)
                .map(s -> new RoadmapImport.Node(s, s, null, null, null, null, 0, List.of()))
                .toList();
        return new RoadmapImport("docker", "Docker", null, kind, 0, cert, List.of(), nodes, List.of());
    }

    private static QuizDoc quizOn(String ref, String node) {
        return new QuizDoc(ref, node, "l1", "Quiz", "d",
                List.of(new QuestionDoc("MCQ", "p ?", "j", 0,
                        List.of(new OptionDoc("a", true, 0), new OptionDoc("b", false, 1)))));
    }

    private static NodeContentDoc contentOn(String node, String quizRef) {
        return new NodeContentDoc(node, List.of(new LessonDoc("l1", "Leçon", 0,
                List.of(new SectionDoc("QUIZ", 0, null, null, null, null, null, quizRef)))));
    }

    private static ParcoursBundle bundle(RoadmapImport rm, List<NodeContentDoc> contents,
            List<QuizDoc> quizzes, List<MasteryDoc> mastery, List<FinalChallengeDoc> fc) {
        return new ParcoursBundle(rm, contents, quizzes, List.of(), fc, mastery, List.of(), List.of());
    }

    private static boolean hasError(ImportReport r, String type, String fragment) {
        return r.entries().stream().anyMatch(e ->
                e.isError() && type.equals(e.type()) && e.message() != null && e.message().contains(fragment));
    }

    @Test
    void bundleValide_aucuneErreur() {
        ParcoursBundle b = bundle(
                roadmap("TECH", null, "n1"),
                List.of(contentOn("n1", "r1")),
                List.of(quizOn("r1", "n1")),
                List.of(), List.of());

        ImportReport r = BundleValidator.validate(b);

        assertEquals(0, r.failed());
        assertEquals(3, r.imported()); // roadmap + content + quiz
        assertTrue(r.entries().stream().noneMatch(Entry::isError));
    }

    @Test
    void refNoeudInconnue_signalee() {
        ParcoursBundle b = bundle(
                roadmap("TECH", null, "n1"),
                List.of(),
                List.of(quizOn("r1", "n2")), // n2 n'existe pas
                List.of(), List.of());

        ImportReport r = BundleValidator.validate(b);

        assertTrue(hasError(r, "quiz", "nœud inconnu"));
    }

    @Test
    void sectionQuiz_refInconnue_signalee() {
        ParcoursBundle b = bundle(
                roadmap("TECH", null, "n1"),
                List.of(contentOn("n1", "absent")), // quizRef sans quiz correspondant
                List.of(quizOn("r1", "n1")),
                List.of(), List.of());

        ImportReport r = BundleValidator.validate(b);

        assertTrue(hasError(r, "content", "quizRef inconnu"));
    }

    @Test
    void tiretCadratin_dansMaitrise_signale() {
        MasteryDoc mt = new MasteryDoc("n1", "m1", "Maîtrise", "obj", null, 1, 1, 1, 1,
                List.of(new CompetencyImport("c", "Compétence", 100)),
                List.of(new QuestionImport("c", 1, null, "SINGLE", "énoncé avec — tiret", null, "j", "rem",
                        List.of(new OptionImport("a", true), new OptionImport("b", false)))));
        ParcoursBundle b = bundle(roadmap("TECH", null, "n1"), List.of(), List.of(), List.of(mt), List.of());

        ImportReport r = BundleValidator.validate(b);

        assertTrue(hasError(r, "mastery", "tiret cadratin"));
    }

    @Test
    void poidsMaitrise_non100_signale() {
        MasteryDoc mt = new MasteryDoc("n1", "m1", "Maitrise", "obj", null, 1, 1, 1, 1,
                List.of(new CompetencyImport("c", "Competence", 50)), // somme != 100
                List.of(new QuestionImport("c", 1, null, "SINGLE", "enonce", null, "j", "rem",
                        List.of(new OptionImport("a", true), new OptionImport("b", false)))));
        ParcoursBundle b = bundle(roadmap("TECH", null, "n1"), List.of(), List.of(), List.of(mt), List.of());

        ImportReport r = BundleValidator.validate(b);

        assertTrue(hasError(r, "mastery", "somme des poids"));
    }

    @Test
    void maitrise_banqueTropMinceParPalier_signale() {
        // masteryPerCompetency = 3 mais seulement 2 questions pour (c, palier 1) -> signalé (SF-95e).
        MasteryDoc mt = new MasteryDoc("n1", "m1", "Maitrise", "obj", null, 2, 3, 1, 9,
                List.of(new CompetencyImport("c", "Competence", 100)),
                List.of(
                        new QuestionImport("c", 1, null, "SINGLE", "q1", null, "j", "rem",
                                List.of(new OptionImport("a", true), new OptionImport("b", false))),
                        new QuestionImport("c", 1, null, "SINGLE", "q2", null, "j", "rem",
                                List.of(new OptionImport("a", true), new OptionImport("b", false)))));
        ParcoursBundle b = bundle(roadmap("TECH", null, "n1"), List.of(), List.of(), List.of(mt), List.of());

        ImportReport r = BundleValidator.validate(b);

        assertTrue(hasError(r, "mastery", "minimum de 3"));
    }

    @Test
    void finalChallenge_poidsInvalides_signale() {
        FinalChallengeDoc fc = new FinalChallengeDoc("n1", "sc1", "Mission", "obj", "brief",
                List.of("c"), Map.of("c", 50), 80, 60, "start",
                List.of(), List.of(), null, null); // poids = 50, pas de nœuds/terminal
        ParcoursBundle b = bundle(roadmap("TECH", null, "n1"), List.of(), List.of(), List.of(), List.of(fc));

        ImportReport r = BundleValidator.validate(b);

        assertTrue(hasError(r, "final-challenge", "somme des pondérations"));
        assertTrue(hasError(r, "final-challenge", "nœud terminal"));
    }

    @Test
    void examenHorsCertification_signale() {
        ParcoursBundle b = new ParcoursBundle(
                roadmap("TECH", null, "n1"), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new ParcoursBundle.ExamDoc("Exam", "MIXED", 60, 70.0, List.of())));

        ImportReport r = BundleValidator.validate(b);

        assertTrue(hasError(r, "exam", "n'est pas une CERTIFICATION"));
    }

    @Test
    void roadmapAbsente_signalee() {
        ImportReport r = BundleValidator.validate(new ParcoursBundle(
                null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        assertEquals(1, r.failed());
        assertTrue(hasError(r, "roadmap", "roadmap absente"));
    }
}
