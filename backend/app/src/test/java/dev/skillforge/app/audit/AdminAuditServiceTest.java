package dev.skillforge.app.audit;

import dev.skillforge.app.audit.application.AdminAuditService;
import dev.skillforge.app.audit.domain.AdminAuditEntry;
import dev.skillforge.app.audit.domain.AdminAuditPort;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class AdminAuditServiceTest {

    @Test
    void clampsLimitBetweenOneAndMax() {
        AtomicInteger captured = new AtomicInteger();
        AdminAuditService service = new AdminAuditService(new CapturingPort(captured));

        service.recent(10_000).collectList().block();
        assertThat(captured.get()).isEqualTo(500);

        service.recent(0).collectList().block();
        assertThat(captured.get()).isEqualTo(1);

        service.recent(42).collectList().block();
        assertThat(captured.get()).isEqualTo(42);
    }

    @Test
    void recordDelegatesToPort() {
        AtomicInteger captured = new AtomicInteger();
        AdminAuditService service = new AdminAuditService(new CapturingPort(captured));

        StepVerifier.create(service.record(UUID.randomUUID(), "POST", "/api/v1/admin/x", 200))
                .verifyComplete();
    }

    private record CapturingPort(AtomicInteger lastLimit) implements AdminAuditPort {
        @Override
        public Mono<Void> record(UUID actorId, String method, String path, int status) {
            return Mono.empty();
        }

        @Override
        public Flux<AdminAuditEntry> recent(int limit) {
            lastLimit.set(limit);
            return Flux.empty();
        }
    }
}
