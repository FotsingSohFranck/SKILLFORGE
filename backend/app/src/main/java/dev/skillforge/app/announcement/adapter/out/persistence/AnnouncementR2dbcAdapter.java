package dev.skillforge.app.announcement.adapter.out.persistence;

import dev.skillforge.app.announcement.domain.Announcement;
import dev.skillforge.app.announcement.domain.AnnouncementPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Adaptateur R2DBC de la bannière d'annonce. Table singleton (id = 1) : lecture avec repli sur
 * {@link Announcement#FALLBACK} si la ligne manque, écriture par upsert. {@code link_label} et
 * {@code link_href} sont nullable (bannière sans lien).
 */
@Component
public class AnnouncementR2dbcAdapter implements AnnouncementPort {

    private static final String UPSERT = """
            INSERT INTO platform_announcement (id, enabled, message, link_label, link_href, updated_at)
            VALUES (1, :enabled, :message, :label, :href, now())
            ON CONFLICT (id) DO UPDATE SET
                enabled = :enabled, message = :message,
                link_label = :label, link_href = :href, updated_at = now()
            """;

    private final DatabaseClient db;

    public AnnouncementR2dbcAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Announcement> get() {
        return db.sql("SELECT enabled, message, link_label, link_href FROM platform_announcement WHERE id = 1")
                .map((row, meta) -> new Announcement(
                        Boolean.TRUE.equals(row.get("enabled", Boolean.class)),
                        row.get("message", String.class),
                        row.get("link_label", String.class),
                        row.get("link_href", String.class)))
                .one()
                .defaultIfEmpty(Announcement.FALLBACK);
    }

    @Override
    public Mono<Announcement> save(Announcement a) {
        DatabaseClient.GenericExecuteSpec spec = db.sql(UPSERT)
                .bind("enabled", a.enabled())
                .bind("message", a.message());
        spec = a.linkLabel() == null ? spec.bindNull("label", String.class) : spec.bind("label", a.linkLabel());
        spec = a.linkHref() == null ? spec.bindNull("href", String.class) : spec.bind("href", a.linkHref());
        return spec.fetch().rowsUpdated().thenReturn(a);
    }
}
