package dev.skillforge.evaluation.domain.mastery;

import java.util.List;
import java.util.UUID;

/**
 * Épreuve de maîtrise adaptative d'un nœud (SF-95). Banque de questions taguées par compétence et
 * difficulté ; le {@link MasteryEngine} sert les questions par difficulté croissante et déclenche
 * de la remédiation sur erreur. La réussite exige de maîtriser toutes les compétences.
 *
 * @param masteryPerCompetency bonnes réponses requises par compétence et par palier de difficulté.
 * @param remediationBurst     questions de renfort injectées après chaque mauvaise réponse.
 * @param maxWrong             budget d'erreurs au-delà duquel l'épreuve est échouée.
 */
public record MasteryTest(
        UUID id,
        UUID nodeId,
        String title,
        String objective,
        String introConcept,
        int passTarget,
        int masteryPerCompetency,
        int remediationBurst,
        int maxWrong,
        List<MasteryCompetency> competencies,
        List<MasteryQuestion> questions) {

    public MasteryTest {
        competencies = List.copyOf(competencies);
        questions = List.copyOf(questions);
        if (masteryPerCompetency < 1) throw new IllegalArgumentException("masteryPerCompetency >= 1");
    }
}
