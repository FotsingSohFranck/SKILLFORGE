package dev.skillforge.app.audit.adapter.in.web;

import dev.skillforge.app.audit.domain.AdminAuditEntry;
import dev.skillforge.app.audit.domain.AdminAuditUseCase;
import dev.skillforge.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Lecture du journal d'audit admin (SF-101). Réservé ADMIN (règle {@code /api/v1/admin/**}).
 * En lecture seule (GET), donc non audité par le filtre.
 */
@RestController
@RequestMapping("/api/v1/admin/audit")
public class AdminAuditController {

    private final AdminAuditUseCase audit;

    public AdminAuditController(AdminAuditUseCase audit) {
        this.audit = audit;
    }

    @GetMapping
    public Mono<ApiResponse<List<AdminAuditEntry>>> recent(
            @RequestParam(name = "limit", defaultValue = "100") int limit) {
        return audit.recent(limit).collectList().map(ApiResponse::ok);
    }
}
