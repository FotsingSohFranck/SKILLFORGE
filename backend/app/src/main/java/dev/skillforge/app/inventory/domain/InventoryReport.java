package dev.skillforge.app.inventory.domain;

import java.util.List;
import java.util.UUID;

/**
 * Rapport d'inventaire des évaluations d'un parcours (SF-99a) : totaux agrégés, couverture par
 * nœud (matrice) et examens blancs de la certification. Projection read-only pour la supervision.
 */
public record InventoryReport(
        String slug,
        String title,
        boolean certification,
        Totals totals,
        List<NodeCoverage> nodes,
        List<ExamSummary> exams) {

    /** Totaux du parcours, dont les nœuds dépourvus de quiz / maîtrise / Final Challenge. */
    public record Totals(
            int nodes,
            int quizzes,
            int quizQuestions,
            int masteryTests,
            int masteryCompetencies,
            int finalChallenges,
            int practicals,
            int codeChallenges,
            int exams,
            int examQuestions,
            int nodesWithoutQuiz,
            int nodesWithoutMastery,
            int nodesWithoutFinalChallenge) {
    }

    /** Couverture d'un nœud (une ligne de la matrice). */
    public record NodeCoverage(
            UUID nodeId,
            String slug,
            String title,
            int position,
            int quizzes,
            int quizQuestions,
            int masteryTests,
            int masteryCompetencies,
            int codeChallenges,
            boolean hasQuiz,
            boolean hasMastery,
            boolean hasFinalChallenge,
            boolean hasPractical) {
    }

    /** Synthèse d'un examen blanc (titre + nombre de questions). */
    public record ExamSummary(UUID examId, String title, int questions) {
    }
}
