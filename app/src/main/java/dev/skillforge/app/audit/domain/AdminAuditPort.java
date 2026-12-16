package dev.skillforge.app.audit.domain;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port de persistance du journal d'audit admin (SF-101). */
public interface AdminAuditPort {

    Mono<Void> record(UUID actorId, String method, String path, int status);

    Flux<AdminAuditEntry> recent(int limit);
}
