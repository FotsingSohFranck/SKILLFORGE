package dev.skillforge.analytics.config;

import dev.skillforge.analytics.application.AdminAnalyticsService;
import dev.skillforge.analytics.application.PlatformStatsService;
import dev.skillforge.analytics.domain.port.in.GetAdminAnalyticsUseCase;
import dev.skillforge.analytics.domain.port.in.GetPlatformStatsUseCase;
import dev.skillforge.analytics.domain.port.out.AdminAnalyticsPort;
import dev.skillforge.analytics.domain.port.out.PlatformStatsPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage du contexte analytics : services applicatifs purs exposés en beans. */
@Configuration
public class AnalyticsConfig {

    @Bean
    GetPlatformStatsUseCase getPlatformStatsUseCase(PlatformStatsPort stats) {
        return new PlatformStatsService(stats);
    }

    @Bean
    GetAdminAnalyticsUseCase getAdminAnalyticsUseCase(AdminAnalyticsPort analytics) {
        return new AdminAnalyticsService(analytics);
    }
}
