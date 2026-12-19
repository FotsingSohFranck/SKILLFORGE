package dev.skillforge.gamification.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.gamification.domain.model.Badge;
import dev.skillforge.gamification.domain.model.Level;
import dev.skillforge.gamification.domain.port.in.ManageGamificationUseCase;
import dev.skillforge.gamification.domain.port.out.GamificationSettingsStore;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Service applicatif (admin) d'édition du barème (SF-101a). Contrôles métier minimaux ; la cohérence
 * de schéma (seuil ≥ 0, type de règle) est garantie par la base.
 */
public class ManageGamificationService implements ManageGamificationUseCase {

    private final GamificationSettingsStore store;

    public ManageGamificationService(GamificationSettingsStore store) {
        this.store = store;
    }

    @Override
    public Flux<Level> listLevels() {
        return store.listLevels();
    }

    @Override
    public Mono<Level> updateLevel(String code, String name, int minXp) {
        if (name == null || name.isBlank()) {
            return Mono.error(new BusinessRuleException("LEVEL_INVALID", "libellé requis"));
        }
        if (minXp < 0) {
            return Mono.error(new BusinessRuleException("LEVEL_INVALID", "seuil d'XP >= 0 requis"));
        }
        return store.updateLevel(code, name.trim(), minXp);
    }

    @Override
    public Flux<Badge> listBadges() {
        return store.listBadges();
    }

    @Override
    public Mono<Badge> updateBadge(String code, String name, Map<String, Object> ruleConfig) {
        if (name == null || name.isBlank()) {
            return Mono.error(new BusinessRuleException("BADGE_INVALID", "libellé requis"));
        }
        return store.updateBadge(code, name.trim(), ruleConfig == null ? Map.of() : ruleConfig);
    }
}
