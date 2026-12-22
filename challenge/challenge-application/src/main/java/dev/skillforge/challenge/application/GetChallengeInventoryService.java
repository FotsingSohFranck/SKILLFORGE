package dev.skillforge.challenge.application;

import dev.skillforge.challenge.domain.port.in.GetChallengeInventoryUseCase;
import dev.skillforge.challenge.domain.port.out.ChallengeInventoryRepository;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Inventaire des Final Challenges : délègue au port de lecture. */
public class GetChallengeInventoryService implements GetChallengeInventoryUseCase {

    private final ChallengeInventoryRepository repository;

    public GetChallengeInventoryService(ChallengeInventoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public Flux<UUID> nodesWithScenario(Collection<UUID> nodeIds) {
        if (nodeIds == null || nodeIds.isEmpty()) {
            return Flux.empty();
        }
        return repository.nodesWithScenario(nodeIds);
    }
}
