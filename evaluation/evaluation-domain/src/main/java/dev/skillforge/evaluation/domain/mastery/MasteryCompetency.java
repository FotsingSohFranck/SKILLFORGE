package dev.skillforge.evaluation.domain.mastery;

/** Compétence évaluée par une épreuve de maîtrise. La somme des poids vaut 100. */
public record MasteryCompetency(String key, String label, int weight) {
}
