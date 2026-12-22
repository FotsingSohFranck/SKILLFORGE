package dev.skillforge.app.audit.domain;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Journal d'audit des actions d'administration (SF-101) : enregistrement d'une action mutante et
 * lecture des entrées récentes.
 */
public interface AdminAuditUseCase {

    /** Enregistre une action admin. Les erreurs d'écriture ne doivent jamais faire échouer l'appel métier. */
    Mono<Void> record(UUID actorId, String method, String path, int status);

    /** Les {@code limit} entrées les plus récentes, les plus récentes d'abord. */
    Flux<AdminAuditEntry> recent(int limit);
}
