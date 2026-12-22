package dev.skillforge.app.announcement.adapter.in.web;

import dev.skillforge.app.announcement.adapter.in.web.dto.AnnouncementDto;
import dev.skillforge.app.announcement.domain.ManageAnnouncementUseCase;
import dev.skillforge.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Administration de la bannière d'annonce (Lot B). Réservé ADMIN via la règle
 * {@code /api/v1/admin/**} de la sécurité iam ; le PUT (mutant) est tracé par le journal d'audit.
 */
@RestController
@RequestMapping("/api/v1/admin/announcement")
public class AdminAnnouncementController {

    private final ManageAnnouncementUseCase useCase;

    public AdminAnnouncementController(ManageAnnouncementUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public Mono<ApiResponse<AnnouncementDto>> get() {
        return useCase.get().map(AnnouncementDto::from).map(ApiResponse::ok);
    }

    @PutMapping
    public Mono<ApiResponse<AnnouncementDto>> update(@Valid @RequestBody AnnouncementDto body) {
        return useCase.update(body.toDomain()).map(AnnouncementDto::from).map(ApiResponse::ok);
    }
}
