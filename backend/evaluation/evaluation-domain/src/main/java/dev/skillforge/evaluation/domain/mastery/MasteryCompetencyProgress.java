package dev.skillforge.evaluation.domain.mastery;

/**
 * Progression de maîtrise d'une compétence (SF-95e) : nombre de paliers maîtrisés sur le total,
 * pour l'écran de résultat détaillé. Référencée par sa clé (le libellé est porté par la session).
 */
public record MasteryCompetencyProgress(String competency, int masteredTiers, int totalTiers) {
}
