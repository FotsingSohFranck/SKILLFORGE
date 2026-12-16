package dev.skillforge.lab.application;

import dev.skillforge.lab.domain.port.in.GetLabInventoryUseCase;
import dev.skillforge.lab.domain.port.out.LabInventoryRepository;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Inventaire des épreuves pratiques : délègue au port de lecture. */
public class GetLabInventoryService implements GetLabInventoryUseCase {

    private final LabInventoryRepository repository;

    public GetLabInventoryService(LabInventoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public Flux<UUID> nodesWithPractical(Collection<UUID> nodeIds) {
        if (nodeIds == null || nodeIds.isEmpty()) {
            return Flux.empty();
        }
        return repository.nodesWithPractical(nodeIds);
    }
}
