package dev.skillforge.challenge.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Vue d'une tentative renvoyée à l'apprenant : le briefing/objectif du scénario, le nœud courant
 * (si en cours) ou le rapport final (si terminée), et l'historique (révision) des décisions prises.
 */
public record AttemptView(
        UUID attemptId,
        AttemptStatus status,
        String briefing,
        String objective,
        ChallengeMode mode,
        String introConcept,
        int estimatedSteps,
        NodeView node,
        GuidanceLevel guidance,
        List<DecisionReview> history,
        ChallengeResult result) {

    public static AttemptView inProgress(UUID attemptId, ScenarioDefinition def, ScenarioNode node,
                                         GuidanceLevel guidance, List<DecisionReview> history) {
        return new AttemptView(attemptId, AttemptStatus.IN_PROGRESS,
                def.briefing(), def.objective(), def.effectiveMode(), def.introConcept(),
                estimatedSteps(def), NodeView.of(node), guidance, history, null);
    }

    public static AttemptView completed(UUID attemptId, ScenarioDefinition def, ChallengeResult result,
                                        List<DecisionReview> history) {
        return new AttemptView(attemptId, AttemptStatus.COMPLETED,
                def.briefing(), def.objective(), def.effectiveMode(), def.introConcept(),
                estimatedSteps(def), null, null, history, result);
    }

    /**
     * Nombre d'étapes de décision estimé = nœuds non terminaux. Le scénario étant un graphe à
     * branches, c'est une estimation (le chemin réel peut être plus court) ; sert uniquement à une
     * barre d'avancement côté apprenant, pas à la notation.
     */
    private static int estimatedSteps(ScenarioDefinition def) {
        return (int) def.nodes().stream().filter(n -> !n.terminal()).count();
    }
}
