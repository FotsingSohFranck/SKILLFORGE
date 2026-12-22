package dev.skillforge.app.announcement.config;

import dev.skillforge.app.announcement.application.AnnouncementService;
import dev.skillforge.app.announcement.domain.AnnouncementPort;
import dev.skillforge.app.announcement.domain.ManageAnnouncementUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage de la bannière d'annonce configurable (Lot B). */
@Configuration
public class AnnouncementConfig {

    @Bean
    ManageAnnouncementUseCase manageAnnouncementUseCase(AnnouncementPort port) {
        return new AnnouncementService(port);
    }
}
