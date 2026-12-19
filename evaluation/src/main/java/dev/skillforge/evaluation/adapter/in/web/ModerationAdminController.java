package dev.skillforge.evaluation.adapter.in.web;

import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.evaluation.domain.moderation.QuestionReportView;
import dev.skillforge.evaluation.domain.port.in.ModerateReportsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

/**
 * File de modération des signalements de questions (SF-101c, côté admin). Réservé ADMIN via
 * {@code /api/v1/admin/**} ; le PUT (mutant) est tracé par le journal d'audit admin (SF-101).
 */
@RestController
@RequestMapping("/api/v1/admin/moderation/reports")
public class ModerationAdminController {

    private final ModerateReportsUseCase moderate;

    public ModerationAdminController(ModerateReportsUseCase moderate) {
        this.moderate = moderate;
    }

    @GetMapping
    public Mono<ApiResponse<List<QuestionReportView>>> list(
            @RequestParam(name = "status", required = false) String status) {
        return moderate.list(status).collectList().map(ApiResponse::ok);
    }

    @PutMapping("/{id}")
    public Mono<ApiResponse<QuestionReportView>> update(
            Principal principal, @PathVariable UUID id, @Valid @RequestBody StatusUpdate body) {
        UUID resolver = UUID.fromString(principal.getName());
        return moderate.updateStatus(id, body.status(), resolver).map(ApiResponse::ok);
    }

    public record StatusUpdate(@NotBlank String status) {
    }
}
