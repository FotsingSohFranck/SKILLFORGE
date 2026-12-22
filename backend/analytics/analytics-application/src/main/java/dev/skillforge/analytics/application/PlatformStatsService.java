package dev.skillforge.analytics.application;

import dev.skillforge.analytics.domain.model.PlatformStats;
import dev.skillforge.analytics.domain.port.in.GetPlatformStatsUseCase;
import dev.skillforge.analytics.domain.port.out.PlatformStatsPort;
import reactor.core.publisher.Mono;

/**
 * Service applicatif du tableau de bord admin : délègue l'agrégation au port sortant.
 * Classe pure (sans Spring) — câblée en bean par {@code AnalyticsConfig}.
 */
public class PlatformStatsService implements GetPlatformStatsUseCase {

    private final PlatformStatsPort stats;

    public PlatformStatsService(PlatformStatsPort stats) {
        this.stats = stats;
    }

    @Override
    public Mono<PlatformStats> getStats() {
        return stats.loadStats();
    }
}
