package dev.skillforge.evaluation.domain.moderation;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Projection d'un signalement pour la file de modération admin (SF-101c) : enrichie du libellé de
 * la question et du quiz, et du nom d'affichage du signaleur (jointure de lecture assumée vers iam).
 */
public record QuestionReportView(
        UUID id,
        UUID questionId,
        String questionPrompt,
        String quizTitle,
        String reporterName,
        String reason,
        String status,
        OffsetDateTime createdAt) {
}
