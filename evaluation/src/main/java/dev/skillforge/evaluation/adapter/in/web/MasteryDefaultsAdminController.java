package dev.skillforge.evaluation.adapter.in.web;

import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.evaluation.domain.mastery.MasteryDefaults;
import dev.skillforge.evaluation.domain.port.in.ManageMasteryDefaultsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Adaptateur entrant (admin) : consultation et mise à jour des paramètres par défaut des épreuves
 * de maîtrise (SF-101b). Réservé ADMIN via la règle {@code /api/v1/admin/**} de la sécurité iam ;
 * le PUT (mutant) est tracé par le journal d'audit admin (SF-101).
 */
@RestController
@RequestMapping("/api/v1/admin/evaluations/mastery-defaults")
public class MasteryDefaultsAdminController {

    private final ManageMasteryDefaultsUseCase useCase;

    public MasteryDefaultsAdminController(ManageMasteryDefaultsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public Mono<ApiResponse<MasteryDefaultsDto>> get() {
        return useCase.get().map(MasteryDefaultsDto::from).map(ApiResponse::ok);
    }

    @PutMapping
    public Mono<ApiResponse<MasteryDefaultsDto>> update(@Valid @RequestBody MasteryDefaultsDto body) {
        return useCase.update(body.toDomain()).map(MasteryDefaultsDto::from).map(ApiResponse::ok);
    }

    /** DTO web des paramètres par défaut de maîtrise. Validation au bord (bornes). */
    public record MasteryDefaultsDto(
            @Min(1) int masteryPerCompetency,
            @Min(0) int remediationBurst,
            @Min(1) int maxWrongFactor) {

        static MasteryDefaultsDto from(MasteryDefaults d) {
            return new MasteryDefaultsDto(d.masteryPerCompetency(), d.remediationBurst(), d.maxWrongFactor());
        }

        MasteryDefaults toDomain() {
            return new MasteryDefaults(masteryPerCompetency, remediationBurst, maxWrongFactor);
        }
    }
}
