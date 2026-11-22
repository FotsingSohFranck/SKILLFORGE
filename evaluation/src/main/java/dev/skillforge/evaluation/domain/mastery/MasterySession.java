package dev.skillforge.evaluation.domain.mastery;

import java.util.List;
import java.util.UUID;

/** Vue de session renvoyée au démarrage et à la reprise d'une épreuve de maîtrise. */
public record MasterySession(
        UUID attemptId,
        String title,
        String objective,
        String introConcept,
        int passTarget,
        List<MasteryCompetency> competencies,
        MasteryStep step) {
}
