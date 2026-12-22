package dev.skillforge.app.announcement;

import dev.skillforge.app.announcement.application.AnnouncementService;
import dev.skillforge.app.announcement.domain.Announcement;
import dev.skillforge.app.announcement.domain.AnnouncementPort;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AnnouncementServiceTest {

    @Test
    void getDelegatesToPort() {
        Announcement stored = new Announcement(false, "Coucou", "Voir", "/parcours");
        AnnouncementService service = new AnnouncementService(new InMemoryPort(stored));

        StepVerifier.create(service.get())
                .assertNext(a -> {
                    assertThat(a.enabled()).isFalse();
                    assertThat(a.message()).isEqualTo("Coucou");
                })
                .verifyComplete();
    }

    @Test
    void updatePersistsViaPort() {
        InMemoryPort port = new InMemoryPort(Announcement.FALLBACK);
        AnnouncementService service = new AnnouncementService(port);

        Announcement next = new Announcement(true, "Nouvelle annonce", "Découvrir", "#parcours");
        StepVerifier.create(service.update(next)).expectNext(next).verifyComplete();
        assertThat(port.current.get().message()).isEqualTo("Nouvelle annonce");
    }

    @Test
    void domainNormalisesBlankLinkToNullAndTrims() {
        Announcement a = new Announcement(true, "  Message  ", "   ", "");
        assertThat(a.message()).isEqualTo("Message");
        assertThat(a.linkLabel()).isNull();
        assertThat(a.linkHref()).isNull();
    }

    /** Port en mémoire : conserve la dernière valeur enregistrée. */
    private static final class InMemoryPort implements AnnouncementPort {
        final AtomicReference<Announcement> current;

        InMemoryPort(Announcement initial) {
            this.current = new AtomicReference<>(initial);
        }

        @Override
        public Mono<Announcement> get() {
            return Mono.just(current.get());
        }

        @Override
        public Mono<Announcement> save(Announcement announcement) {
            current.set(announcement);
            return Mono.just(announcement);
        }
    }
}
