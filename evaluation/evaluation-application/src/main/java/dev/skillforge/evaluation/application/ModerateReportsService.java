package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.evaluation.domain.moderation.QuestionReportView;
import dev.skillforge.evaluation.domain.moderation.ReportStatus;
import dev.skillforge.evaluation.domain.port.in.ModerateReportsUseCase;
import dev.skillforge.evaluation.domain.port.out.QuestionReportStore;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * File de modération admin (SF-101c). Le filtre de liste accepte un statut valide ou vide (= tous) ;
 * la mise à jour n'accepte que RESOLVED ou DISMISSED (clore un signalement).
 */
public class ModerateReportsService implements ModerateReportsUseCase {

    private final QuestionReportStore store;

    public ModerateReportsService(QuestionReportStore store) {
        this.store = store;
    }

    @Override
    public Flux<QuestionReportView> list(String status) {
        if (status != null && !status.isBlank() && !ReportStatus.isValid(status)) {
            return Flux.error(new BusinessRuleException("REPORT_STATUS_INVALID", "statut inconnu : " + status));
        }
        return store.listByStatus(status == null || status.isBlank() ? null : status);
    }

    @Override
    public Mono<QuestionReportView> updateStatus(UUID id, String status, UUID resolverId) {
        if (!ReportStatus.RESOLVED.name().equals(status) && !ReportStatus.DISMISSED.name().equals(status)) {
            return Mono.error(new BusinessRuleException(
                    "REPORT_STATUS_INVALID", "statut cible attendu : RESOLVED ou DISMISSED"));
        }
        return store.updateStatus(id, status, resolverId);
    }
}
