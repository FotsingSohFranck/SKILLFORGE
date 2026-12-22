package dev.skillforge.evaluation.domain.model;

import java.util.UUID;

/**
 * Projections de lecture pour l'inventaire des évaluations (SF-99a). Agrégats purement
 * quantitatifs utilisés par la supervision admin (aucune donnée métier détaillée).
 */
public final class EvaluationInventory {

    private EvaluationInventory() {
    }

    /** Comptes d'évaluations rattachés à un nœud (quiz, questions, maîtrise, défis de code). */
    public record NodeEvalCount(
            UUID nodeId,
            int quizzes,
            int quizQuestions,
            int masteryTests,
            int masteryCompetencies,
            int codeChallenges) {
    }

    /** Synthèse d'un examen blanc (titre + nombre de questions). */
    public record ExamInventory(UUID examId, String title, int questions) {
    }
}
