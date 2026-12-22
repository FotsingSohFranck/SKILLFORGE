package dev.skillforge.evaluation.domain.port.in;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port entrant : savoir si un nœud dispose d'une banque de maîtrise (SF-95e, gating du bouton). */
public interface GetMasteryAvailabilityUseCase {

    Mono<Boolean> isAvailable(UUID nodeId);
}
