package dev.skillforge.challenge.domain.port.in;

import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/**
 * Lecture d'inventaire des Final Challenges (SF-99a) : parmi les nœuds fournis, ceux qui possèdent
 * un scénario de fin de nœud. Projection read-only pour la supervision admin.
 */
public interface GetChallengeInventoryUseCase {

    /** Identifiants des nœuds (parmi {@code nodeIds}) disposant d'un Final Challenge. */
    Flux<UUID> nodesWithScenario(Collection<UUID> nodeIds);
}
