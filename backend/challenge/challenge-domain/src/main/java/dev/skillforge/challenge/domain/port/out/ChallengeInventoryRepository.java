package dev.skillforge.challenge.domain.port.out;

import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Port de lecture d'inventaire des Final Challenges (SF-99a). */
public interface ChallengeInventoryRepository {

    Flux<UUID> nodesWithScenario(Collection<UUID> nodeIds);
}
