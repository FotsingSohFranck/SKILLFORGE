package dev.skillforge.app.announcement.domain;

import reactor.core.publisher.Mono;

/** Cas d'usage : consulter et mettre à jour la bannière d'annonce (admin + lecture publique). */
public interface ManageAnnouncementUseCase {

    Mono<Announcement> get();

    Mono<Announcement> update(Announcement announcement);
}
