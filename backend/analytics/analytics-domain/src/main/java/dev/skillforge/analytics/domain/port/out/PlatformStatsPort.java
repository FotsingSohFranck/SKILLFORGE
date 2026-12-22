package dev.skillforge.analytics.domain.port.out;

import dev.skillforge.analytics.domain.model.PlatformStats;
import reactor.core.publisher.Mono;

/** Port sortant d'agrégation : charge les compteurs globaux de la plateforme (lecture seule). */
public interface PlatformStatsPort {

    Mono<PlatformStats> loadStats();
}
