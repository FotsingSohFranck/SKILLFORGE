package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.evaluation.domain.port.in.ReportQuestionUseCase;
import dev.skillforge.evaluation.domain.port.out.QuestionReportStore;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Signalement d'une question par un apprenant (SF-101c). Motif requis, longueur bornée. */
public class ReportQuestionService implements ReportQuestionUseCase {

    private static final int MAX_REASON = 2000;

    private final QuestionReportStore store;

    public ReportQuestionService(QuestionReportStore store) {
        this.store = store;
    }

    @Override
    public Mono<UUID> report(UUID questionId, UUID reporterId, String reason) {
        if (questionId == null) {
            return Mono.error(new BusinessRuleException("REPORT_INVALID", "question requise"));
        }
        if (reason == null || reason.isBlank()) {
            return Mono.error(new BusinessRuleException("REPORT_INVALID", "motif requis"));
        }
        String trimmed = reason.strip();
        if (trimmed.length() > MAX_REASON) {
            trimmed = trimmed.substring(0, MAX_REASON);
        }
        return store.create(questionId, reporterId, trimmed);
    }
}
