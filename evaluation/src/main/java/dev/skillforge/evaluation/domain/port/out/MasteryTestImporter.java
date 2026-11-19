package dev.skillforge.evaluation.domain.port.out;

import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port sortant : persistance idempotente d'une épreuve de maîtrise (upsert par nœud). */
public interface MasteryTestImporter {
    Mono<UUID> save(MasteryTest test);
}
