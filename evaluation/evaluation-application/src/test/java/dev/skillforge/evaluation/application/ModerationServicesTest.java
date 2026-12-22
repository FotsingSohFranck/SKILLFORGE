package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.evaluation.domain.moderation.QuestionReportView;
import dev.skillforge.evaluation.domain.port.out.QuestionReportStore;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** SF-101c : validation côté apprenant (signalement) et côté admin (modération). */
class ModerationServicesTest {

    private final AtomicReference<String> createdReason = new AtomicReference<>();

    private QuestionReportStore store() {
        return new QuestionReportStore() {
            @Override
            public Mono<UUID> create(UUID questionId, UUID reporterId, String reason) {
                createdReason.set(reason);
                return Mono.just(UUID.randomUUID());
            }

            @Override
            public Flux<QuestionReportView> listByStatus(String status) {
                return Flux.empty();
            }

            @Override
            public Mono<QuestionReportView> updateStatus(UUID id, String status, UUID resolverId) {
                return Mono.just(new QuestionReportView(id, UUID.randomUUID(), "Q", "Quiz", "Alice",
                        "motif", status, null));
            }
        };
    }

    @Test
    void signalement_valide_delegue() {
        ReportQuestionService service = new ReportQuestionService(store());
        StepVerifier.create(service.report(UUID.randomUUID(), UUID.randomUUID(), "  Réponse B fausse "))
                .expectNextCount(1).verifyComplete();
    }

    @Test
    void signalement_rejette_motif_vide() {
        ReportQuestionService service = new ReportQuestionService(store());
        StepVerifier.create(service.report(UUID.randomUUID(), UUID.randomUUID(), "   "))
                .expectErrorMatches(e -> e instanceof BusinessRuleException b && b.code().equals("REPORT_INVALID"))
                .verify();
    }

    @Test
    void moderation_rejette_statut_cible_invalide() {
        ModerateReportsService service = new ModerateReportsService(store());
        StepVerifier.create(service.updateStatus(UUID.randomUUID(), "OPEN", UUID.randomUUID()))
                .expectErrorMatches(e -> e instanceof BusinessRuleException b
                        && b.code().equals("REPORT_STATUS_INVALID"))
                .verify();
    }

    @Test
    void moderation_accepte_resolved() {
        ModerateReportsService service = new ModerateReportsService(store());
        StepVerifier.create(service.updateStatus(UUID.randomUUID(), "RESOLVED", UUID.randomUUID()))
                .expectNextMatches(v -> v.status().equals("RESOLVED"))
                .verifyComplete();
    }
}
