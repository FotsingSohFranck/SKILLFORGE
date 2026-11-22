package dev.skillforge.evaluation.domain.port.in;

import java.util.List;
import java.util.UUID;

/**
 * Commande d'import d'une épreuve de maîtrise (pivot SF-95). Le {@code nodeId} est résolu en amont
 * par la pipeline de contenu (slug → UUID). Upsert idempotent par nœud côté adaptateur.
 */
public record MasteryImport(
        UUID nodeId,
        String ref,
        String title,
        String objective,
        String introConcept,
        Integer passTarget,
        Integer masteryPerCompetency,
        Integer remediationBurst,
        Integer maxWrong,
        List<CompetencyImport> competencies,
        List<QuestionImport> questions) {

    public record CompetencyImport(String key, String label, Integer weight) {
    }

    public record QuestionImport(
            String competency,
            Integer difficulty,
            String subtheme,
            String type,
            String prompt,
            String code,
            String justification,
            String remediation,
            List<OptionImport> options) {
    }

    public record OptionImport(String label, Boolean correct) {
    }
}
