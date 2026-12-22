package dev.skillforge.app.media.adapter.out.persistence;

import dev.skillforge.app.media.domain.MediaOverride;
import dev.skillforge.app.media.domain.MediaRegistry;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;

/** Registre R2DBC des images remplacées (table {@code media_override}). */
@Component
public class MediaRegistryR2dbcAdapter implements MediaRegistry {

    private final DatabaseClient db;

    public MediaRegistryR2dbcAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<MediaOverride> list() {
        return db.sql("SELECT image_key, width, height, updated_at FROM media_override ORDER BY image_key")
                .map((row, meta) -> new MediaOverride(
                        row.get("image_key", String.class),
                        row.get("width", Integer.class),
                        row.get("height", Integer.class),
                        row.get("updated_at", OffsetDateTime.class).toInstant()))
                .all();
    }

    @Override
    public Mono<MediaOverride> upsert(MediaOverride o) {
        return db.sql("INSERT INTO media_override (image_key, width, height, updated_at) "
                        + "VALUES (:k, :w, :h, now()) "
                        + "ON CONFLICT (image_key) DO UPDATE SET width = :w, height = :h, updated_at = now()")
                .bind("k", o.imageKey())
                .bind("w", o.width())
                .bind("h", o.height())
                .fetch().rowsUpdated()
                .thenReturn(o);
    }

    @Override
    public Mono<Void> remove(String key) {
        return db.sql("DELETE FROM media_override WHERE image_key = :k")
                .bind("k", key)
                .fetch().rowsUpdated()
                .then();
    }
}
