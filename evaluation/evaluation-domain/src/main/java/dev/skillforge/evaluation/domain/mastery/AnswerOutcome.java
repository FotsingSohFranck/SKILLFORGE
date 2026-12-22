package dev.skillforge.evaluation.domain.mastery;

/**
 * Retour immédiat après une réponse : justesse, justification (compréhension profonde), rappel de
 * remédiation le cas échéant, et l'étape suivante (prochaine question ou fin).
 */
public record AnswerOutcome(
        boolean correct,
        boolean graded,
        String justification,
        String remediation,
        MasteryStep next) {
}
