package dev.skillforge.lab.domain.port.in;

import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/**
 * Lecture d'inventaire des épreuves pratiques (SF-99a) : parmi les nœuds fournis, ceux qui
 * possèdent une tâche pratique de lab. Projection read-only pour la supervision admin.
 */
public interface GetLabInventoryUseCase {

    /** Identifiants des nœuds (parmi {@code nodeIds}) disposant d'une épreuve pratique. */
    Flux<UUID> nodesWithPractical(Collection<UUID> nodeIds);
}
