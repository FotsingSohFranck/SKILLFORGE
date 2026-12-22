package dev.skillforge.gamification.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.gamification.domain.model.Badge;
import dev.skillforge.gamification.domain.model.BadgeId;
import dev.skillforge.gamification.domain.model.Level;
import dev.skillforge.gamification.domain.port.out.GamificationSettingsStore;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** SF-101a : validation et délégation de l'édition du barème. */
class ManageGamificationServiceTest {

    private final AtomicReference<String> updatedLevelCode = new AtomicReference<>();

    private GamificationSettingsStore storeStub() {
        return new GamificationSettingsStore() {
            @Override
            public Flux<Level> listLevels() {
                return Flux.just(new Level("BEGINNER", "Débutant", 0, 1));
            }

            @Override
            public Mono<Level> updateLevel(String code, String name, int minXp) {
                updatedLevelCode.set(code);
                return Mono.just(new Level(code, name, minXp, 1));
            }

            @Override
            public Flux<Badge> listBadges() {
                return Flux.just(new Badge(new BadgeId(UUID.randomUUID()), "FIRST", "Premier", "XP_THRESHOLD",
                        Map.of("xp", 100)));
            }

            @Override
            public Mono<Badge> updateBadge(String code, String name, Map<String, Object> ruleConfig) {
                return Mono.just(new Badge(new BadgeId(UUID.randomUUID()), code, name, "XP_THRESHOLD", ruleConfig));
            }
        };
    }

    @Test
    void met_a_jour_un_palier_valide() {
        ManageGamificationService service = new ManageGamificationService(storeStub());
        StepVerifier.create(service.updateLevel("NOVICE", "Novice", 500))
                .expectNextMatches(l -> l.name().equals("Novice") && l.minXp() == 500)
                .verifyComplete();
    }

    @Test
    void rejette_un_seuil_negatif() {
        ManageGamificationService service = new ManageGamificationService(storeStub());
        StepVerifier.create(service.updateLevel("NOVICE", "Novice", -1))
                .expectErrorMatches(e -> e instanceof BusinessRuleException b && b.code().equals("LEVEL_INVALID"))
                .verify();
    }

    @Test
    void rejette_un_libelle_de_badge_vide() {
        ManageGamificationService service = new ManageGamificationService(storeStub());
        StepVerifier.create(service.updateBadge("FIRST", "  ", Map.of("xp", 200)))
                .expectErrorMatches(e -> e instanceof BusinessRuleException b && b.code().equals("BADGE_INVALID"))
                .verify();
    }
}
