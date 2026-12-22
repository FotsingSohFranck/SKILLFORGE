package dev.skillforge.evaluation.adapter.in.web.mapper;

import dev.skillforge.evaluation.adapter.in.web.dto.MasteryDtos;
import dev.skillforge.evaluation.domain.mastery.AnswerOutcome;
import dev.skillforge.evaluation.domain.mastery.MasterySession;
import dev.skillforge.evaluation.domain.mastery.MasteryStep;
import dev.skillforge.evaluation.domain.mastery.QuestionView;

/** Mapping domaine → DTO pour l'épreuve de maîtrise. */
public final class MasteryWebMapper {

    private MasteryWebMapper() {
    }

    public static MasteryDtos.SessionDto toDto(MasterySession s) {
        var comps = s.competencies().stream()
                .map(c -> new MasteryDtos.CompetencyDto(c.key(), c.label(), c.weight()))
                .toList();
        return new MasteryDtos.SessionDto(s.attemptId(), s.title(), s.objective(), s.introConcept(),
                s.passTarget(), comps, toDto(s.step()));
    }

    public static MasteryDtos.AnswerDto toDto(AnswerOutcome o) {
        return new MasteryDtos.AnswerDto(o.correct(), o.graded(), o.justification(), o.remediation(),
                toDto(o.next()));
    }

    public static MasteryDtos.StepDto toDto(MasteryStep step) {
        var progress = step.competencyProgress().stream()
                .map(p -> new MasteryDtos.CompetencyProgressDto(p.competency(), p.masteredTiers(), p.totalTiers()))
                .toList();
        return new MasteryDtos.StepDto(step.status().name(), step.served(), step.correctTotal(),
                step.wrongTotal(), step.masteryProgress(), progress, toDto(step.question()));
    }

    private static MasteryDtos.QuestionDto toDto(QuestionView q) {
        if (q == null) return null;
        return new MasteryDtos.QuestionDto(q.index(), q.competency(), q.difficulty(), q.remediation(),
                q.type(), q.prompt(), q.code(), q.options());
    }
}
