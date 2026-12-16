package dev.skillforge.lab.domain.port.out;

import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Port de lecture d'inventaire des épreuves pratiques (SF-99a). */
public interface LabInventoryRepository {

    Flux<UUID> nodesWithPractical(Collection<UUID> nodeIds);
}
