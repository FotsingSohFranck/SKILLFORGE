package dev.skillforge.app.importing.domain;

import dev.skillforge.catalogue.domain.port.in.RoadmapImport;
import dev.skillforge.challenge.domain.model.ChallengeMode;
import dev.skillforge.challenge.domain.model.CriticalCondition;
import dev.skillforge.challenge.domain.model.ScenarioNode;
import dev.skillforge.evaluation.domain.port.in.MasteryImport;

import java.util.List;
import java.util.Map;

/**
 * Bundle d'import d'un parcours complet (image de {@code loadParcoursDocs} du pipeline Node).
 * Rassemble, en un seul payload JSON, les documents authorés d'un parcours. Les références y sont
 * exprimées par <em>slug</em>/<em>ref</em> ; l'orchestrateur ({@code ImportParcoursService}) les
 * résout en UUID avant d'appeler les use cases d'import de chaque contexte.
 *
 * <p>Modèle d'entrée neutre (couche d'assemblage) : {@code roadmap} réutilise directement le pivot
 * du contexte catalogue ; les autres documents portent les refs à résoudre.
 */
public record ParcoursBundle(
        RoadmapImport roadmap,
        List<NodeContentDoc> contents,
        List<QuizDoc> quizzes,
        List<ChallengeDoc> challenges,
        List<FinalChallengeDoc> finalChallenges,
        List<MasteryDoc> masteryTests,
        List<PracticalDoc> practicals,
        List<ExamDoc> exams) {

    /** Contenu d'un nœud, référencé par le slug du nœud. */
    public record NodeContentDoc(String node, List<LessonDoc> lessons) {
    }

    public record LessonDoc(String slug, String title, Integer position, List<SectionDoc> sections) {
    }

    /** Section de leçon ; {@code quizRef} est une référence logique résolue en UUID de quiz. */
    public record SectionDoc(
            String type,
            Integer position,
            String title,
            String body,
            String codeLanguage,
            String diagramFormat,
            String solution,
            String quizRef) {
    }

    /** Quiz authoré : {@code ref} (ref logique du quiz), {@code node}/{@code lesson} (slugs). */
    public record QuizDoc(
            String ref,
            String node,
            String lesson,
            String title,
            String description,
            List<QuestionDoc> questions) {
    }

    public record QuestionDoc(
            String type,
            String prompt,
            String justification,
            Integer position,
            List<OptionDoc> options) {
    }

    public record OptionDoc(String label, Boolean correct, Integer position) {
    }

    /** Défi de code authoré, référencé par le slug du nœud (et éventuellement de la leçon). */
    public record ChallengeDoc(
            String node,
            String lesson,
            String title,
            String statement,
            String skeleton,
            String solution,
            List<String> keyPoints,
            String language) {
    }

    /**
     * Final Challenge (scénario de fin de nœud) authoré : image de {@code ScenarioDefinition}, mais
     * le nœud est référencé par {@code nodeSlug} (résolu en UUID à l'import).
     */
    public record FinalChallengeDoc(
            String nodeSlug,
            String scenarioKey,
            String title,
            String objective,
            String briefing,
            List<String> competencies,
            Map<String, Integer> competencyWeights,
            int passThreshold,
            int renforceThreshold,
            String initialNodeId,
            List<ScenarioNode> nodes,
            List<CriticalCondition> criticalConditions,
            ChallengeMode mode,
            String introConcept) {
    }

    /** Épreuve de maîtrise authorée : image de {@code MasteryImport}, nœud référencé par slug. */
    public record MasteryDoc(
            String node,
            String ref,
            String title,
            String objective,
            String introConcept,
            Integer passTarget,
            Integer masteryPerCompetency,
            Integer remediationBurst,
            Integer maxWrong,
            List<MasteryImport.CompetencyImport> competencies,
            List<MasteryImport.QuestionImport> questions) {
    }

    /** Épreuve pratique (lab) authorée, nœud référencé par slug. */
    public record PracticalDoc(
            String node,
            String title,
            String image,
            String instructions,
            String workspaceSeed,
            String validationRef,
            Integer timeoutSeconds,
            Boolean requiresPractical,
            String expectedPath) {
    }

    /** Examen blanc authoré (certification). Items référençant domaines (nom) et questions MCQ (ref + index). */
    public record ExamDoc(
            String title,
            String format,
            Integer durationMinutes,
            Double passingScore,
            List<ExamItemDoc> items) {
    }

    /**
     * Item d'examen authoré. {@code MCQ} : question résolue via {@code quizRef} + {@code questionIndex} ;
     * {@code TASK} : {@code prompt} + {@code taskSolution}.
     */
    public record ExamItemDoc(
            String domain,
            String kind,
            String quizRef,
            Integer questionIndex,
            String prompt,
            String taskSolution,
            Double points,
            Integer position) {
    }
}
