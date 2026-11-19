package dev.skillforge.evaluation.domain.mastery;

/**
 * Entrée du journal d'une tentative : la question servie (index), si c'était de la remédiation, et
 * la valeur passée au moteur ({@code true} = bonne réponse, ou simple accusé pour un renfort).
 * Rejouer le journal dans un {@link MasteryRun} reconstruit l'état exact (moteur déterministe).
 */
public record MasteryEvent(int questionIndex, boolean remediation, boolean correct) {
}
