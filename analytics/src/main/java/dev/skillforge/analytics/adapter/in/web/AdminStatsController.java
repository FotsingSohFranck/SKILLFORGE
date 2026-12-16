package dev.skillforge.analytics.adapter.in.web;

import dev.skillforge.analytics.adapter.in.web.dto.PlatformStatsResponse;
import dev.skillforge.analytics.domain.port.in.GetPlatformStatsUseCase;
import dev.skillforge.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Agrégats globaux pour le tableau de bord d'administration (SF-97b).
 * Réservé au rôle ADMIN (autorisation appliquée par la {@code SecurityWebFilterChain}
 * sur {@code /api/v1/admin/**}). La santé système est servie séparément par
 * {@code /actuator/health} (public).
 */
@RestController
@RequestMapping("/api/v1/admin/stats")
public class AdminStatsController {

    private final GetPlatformStatsUseCase getStats;

    public AdminStatsController(GetPlatformStatsUseCase getStats) {
        this.getStats = getStats;
    }

    @GetMapping
    public Mono<ApiResponse<PlatformStatsResponse>> stats() {
        return getStats.getStats()
                .map(PlatformStatsResponse::from)
                .map(ApiResponse::ok);
    }
}
