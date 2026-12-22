package dev.skillforge.app.announcement.domain;

import reactor.core.publisher.Mono;

/** Port de persistance de la bannière d'annonce (table singleton). */
public interface AnnouncementPort {

    Mono<Announcement> get();

    Mono<Announcement> save(Announcement announcement);
}
