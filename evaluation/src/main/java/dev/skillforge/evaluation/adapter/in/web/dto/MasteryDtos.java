package dev.skillforge.evaluation.adapter.in.web.dto;

import java.util.List;
import java.util.UUID;

/** DTOs web de l'épreuve de maîtrise (SF-95), regroupés. Aucune correction n'est exposée. */
public final class MasteryDtos {

    private MasteryDtos() {
    }

    public record SessionDto(
            UUID attemptId,
            String title,
            String objective,
            String introConcept,
            int passTarget,
            List<CompetencyDto> competencies,
            StepDto step) {
    }

    public record CompetencyDto(String key, String label, int weight) {
    }

    public record StepDto(
            String status,
            int served,
            int correctTotal,
            int wrongTotal,
            double masteryProgress,
            List<CompetencyProgressDto> competencyProgress,
            QuestionDto question) {
    }

    public record CompetencyProgressDto(String competency, int masteredTiers, int totalTiers) {
    }

    public record QuestionDto(
            int index,
            String competency,
            int difficulty,
            boolean remediation,
            String type,
            String prompt,
            String code,
            List<String> options) {
    }

    public record AnswerRequest(List<Integer> chosen) {
    }

    public record AnswerDto(
            boolean correct,
            boolean graded,
            String justification,
            String remediation,
            StepDto next) {
    }
}
