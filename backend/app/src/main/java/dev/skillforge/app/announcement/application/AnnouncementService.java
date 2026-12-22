package dev.skillforge.app.announcement.application;

import dev.skillforge.app.announcement.domain.Announcement;
import dev.skillforge.app.announcement.domain.AnnouncementPort;
import dev.skillforge.app.announcement.domain.ManageAnnouncementUseCase;
import reactor.core.publisher.Mono;

/** Service de la bannière d'annonce : délègue au port de persistance (singleton). */
public class AnnouncementService implements ManageAnnouncementUseCase {

    private final AnnouncementPort port;

    public AnnouncementService(AnnouncementPort port) {
        this.port = port;
    }

    @Override
    public Mono<Announcement> get() {
        return port.get();
    }

    @Override
    public Mono<Announcement> update(Announcement announcement) {
        return port.save(announcement);
    }
}
