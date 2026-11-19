package dev.skillforge.evaluation.domain.mastery;

import java.util.List;

/**
 * Question de la banque de maîtrise. {@code correct} des options n'est pas exposé au client avant
 * réponse. {@code type} est libre (MCQ, MULTI, TRUE_FALSE, ORDERING, DIAGNOSIS, CODE) ; le moteur
 * ne dépend que de la justesse.
 */
public record MasteryQuestion(
        String competency,
        int difficulty,
        String subtheme,
        String type,
        String prompt,
        String code,
        String justification,
        String remediation,
        List<MasteryOption> options) {

    public MasteryQuestion {
        options = List.copyOf(options);
    }

    /** Vrai si l'ensemble des options choisies correspond exactement aux options correctes. */
    public boolean isCorrect(List<Integer> chosen) {
        var correctIdx = new java.util.HashSet<Integer>();
        for (int i = 0; i < options.size(); i++) if (options.get(i).correct()) correctIdx.add(i);
        return correctIdx.equals(new java.util.HashSet<>(chosen));
    }
}
