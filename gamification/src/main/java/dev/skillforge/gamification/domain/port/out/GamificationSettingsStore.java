package dev.skillforge.gamification.domain.port.out;

import dev.skillforge.gamification.domain.model.Badge;
import dev.skillforge.gamification.domain.model.Level;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Port sortant d'administration du barème (SF-101a) : lecture et mise à jour des paliers de niveau
 * et des définitions de badges. L'édition reste volontairement limitée aux champs sûrs — le
 * {@code rule_type} d'un badge (lié à la logique d'attribution) et les {@code code}/{@code position}
 * ne sont pas modifiables ici.
 */
public interface GamificationSettingsStore {

    Flux<Level> listLevels();

    /** Met à jour le libellé et le seuil d'XP d'un palier (identifié par {@code code}). */
    Mono<Level> updateLevel(String code, String name, int minXp);

    Flux<Badge> listBadges();

    /** Met à jour le libellé et les paramètres de règle d'un badge (identifié par {@code code}). */
    Mono<Badge> updateBadge(String code, String name, Map<String, Object> ruleConfig);
}
