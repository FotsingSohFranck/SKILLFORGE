package dev.skillforge.app.audit.application;

import dev.skillforge.app.audit.domain.AdminAuditEntry;
import dev.skillforge.app.audit.domain.AdminAuditPort;
import dev.skillforge.app.audit.domain.AdminAuditUseCase;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Service d'audit admin : délègue au port de persistance (SF-101). */
public class AdminAuditService implements AdminAuditUseCase {

    private static final int MAX_LIMIT = 500;

    private final AdminAuditPort port;

    public AdminAuditService(AdminAuditPort port) {
        this.port = port;
    }

    @Override
    public Mono<Void> record(UUID actorId, String method, String path, int status) {
        return port.record(actorId, method, path, status);
    }

    @Override
    public Flux<AdminAuditEntry> recent(int limit) {
        int safe = Math.max(1, Math.min(limit, MAX_LIMIT));
        return port.recent(safe);
    }
}
