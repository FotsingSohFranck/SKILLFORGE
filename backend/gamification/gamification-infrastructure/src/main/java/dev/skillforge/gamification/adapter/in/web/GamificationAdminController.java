package dev.skillforge.gamification.adapter.in.web;

import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.gamification.domain.model.Badge;
import dev.skillforge.gamification.domain.model.Level;
import dev.skillforge.gamification.domain.port.in.ManageGamificationUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Administration du barème (SF-101a) : édition des paliers de niveau (libellé, seuil XP) et des
 * badges (libellé, paramètres de règle). Réservé ADMIN via {@code /api/v1/admin/**} ; les PUT
 * (mutants) sont tracés par le journal d'audit admin (SF-101).
 */
@RestController
@RequestMapping("/api/v1/admin/gamification")
public class GamificationAdminController {

    private final ManageGamificationUseCase useCase;

    public GamificationAdminController(ManageGamificationUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/levels")
    public Mono<ApiResponse<List<LevelDto>>> listLevels() {
        return useCase.listLevels().map(LevelDto::from).collectList().map(ApiResponse::ok);
    }

    @PutMapping("/levels/{code}")
    public Mono<ApiResponse<LevelDto>> updateLevel(@PathVariable String code,
            @Valid @RequestBody LevelUpdate body) {
        return useCase.updateLevel(code, body.name(), body.minXp()).map(LevelDto::from).map(ApiResponse::ok);
    }

    @GetMapping("/badges")
    public Mono<ApiResponse<List<BadgeDefDto>>> listBadges() {
        return useCase.listBadges().map(BadgeDefDto::from).collectList().map(ApiResponse::ok);
    }

    @PutMapping("/badges/{code}")
    public Mono<ApiResponse<BadgeDefDto>> updateBadge(@PathVariable String code,
            @Valid @RequestBody BadgeUpdate body) {
        return useCase.updateBadge(code, body.name(), body.ruleConfig()).map(BadgeDefDto::from).map(ApiResponse::ok);
    }

    // --- DTOs ---

    public record LevelDto(String code, String name, int minXp, int position) {
        static LevelDto from(Level l) {
            return new LevelDto(l.code(), l.name(), l.minXp(), l.position());
        }
    }

    public record LevelUpdate(@NotBlank String name, @Min(0) int minXp) {
    }

    public record BadgeDefDto(String code, String name, String ruleType, Map<String, Object> ruleConfig) {
        static BadgeDefDto from(Badge b) {
            return new BadgeDefDto(b.code(), b.name(), b.ruleType(), b.ruleConfig());
        }
    }

    public record BadgeUpdate(@NotBlank String name, Map<String, Object> ruleConfig) {
    }
}
