package dev.skillforge.gamification.domain.port.in;

import dev.skillforge.gamification.domain.model.Badge;
import dev.skillforge.gamification.domain.model.Level;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/** Port entrant (admin) : consultation et édition du barème XP/niveaux et des badges (SF-101a). */
public interface ManageGamificationUseCase {

    Flux<Level> listLevels();

    Mono<Level> updateLevel(String code, String name, int minXp);

    Flux<Badge> listBadges();

    Mono<Badge> updateBadge(String code, String name, Map<String, Object> ruleConfig);
}
