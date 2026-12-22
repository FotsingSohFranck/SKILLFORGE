package dev.skillforge.analytics.domain.port.in;

import dev.skillforge.analytics.domain.model.PlatformStats;
import reactor.core.publisher.Mono;

/** Cas d'usage : fournir les agrégats globaux de la plateforme (tableau de bord admin, SF-97b). */
public interface GetPlatformStatsUseCase {

    Mono<PlatformStats> getStats();
}
