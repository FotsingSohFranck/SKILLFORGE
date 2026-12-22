package dev.skillforge.evaluation.domain.mastery;

/**
 * Instantané du déroulé après une action : statut, compteurs, progression de maîtrise [0,1] et la
 * prochaine question à répondre ({@code null} si l'épreuve est terminée).
 */
public record MasteryStep(
        MasteryStatus status,
        int served,
        int correctTotal,
        int wrongTotal,
        double masteryProgress,
        java.util.List<MasteryCompetencyProgress> competencyProgress,
        QuestionView question) {
}
