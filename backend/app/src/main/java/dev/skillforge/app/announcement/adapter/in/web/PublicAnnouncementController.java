package dev.skillforge.app.announcement.adapter.in.web;

import dev.skillforge.app.announcement.adapter.in.web.dto.AnnouncementDto;
import dev.skillforge.app.announcement.domain.ManageAnnouncementUseCase;
import dev.skillforge.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Lecture publique de la bannière d'annonce (consommée par la landing, sans authentification).
 * Le chemin est ouvert dans la configuration de sécurité iam.
 */
@RestController
@RequestMapping("/api/v1/announcement")
public class PublicAnnouncementController {

    private final ManageAnnouncementUseCase useCase;

    public PublicAnnouncementController(ManageAnnouncementUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public Mono<ApiResponse<AnnouncementDto>> get() {
        return useCase.get().map(AnnouncementDto::from).map(ApiResponse::ok);
    }
}
