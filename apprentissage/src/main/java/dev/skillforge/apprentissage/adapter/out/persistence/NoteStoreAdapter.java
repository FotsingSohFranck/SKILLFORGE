package dev.skillforge.apprentissage.adapter.out.persistence;

import dev.skillforge.apprentissage.domain.model.LearnerId;
import dev.skillforge.apprentissage.domain.model.Note;
import dev.skillforge.apprentissage.domain.model.NoteTarget;
import dev.skillforge.apprentissage.domain.port.out.NoteStore;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Persistance R2DBC des notes personnelles (une note par apprenant × cible). */
@Component
public class NoteStoreAdapter implements NoteStore {

    private final DatabaseClient db;

    public NoteStoreAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Note> upsert(LearnerId learner, NoteTarget target, UUID targetId, UUID roadmapId, UUID nodeId,
                             String body) {
        return db.sql("INSERT INTO notes(user_id, target_type, target_id, roadmap_id, node_id, body) "
                        + "VALUES (:uid, :type, :tid, :rid, :nid, :body) "
                        + "ON CONFLICT (user_id, target_type, target_id) DO UPDATE SET "
                        + "body = EXCLUDED.body, roadmap_id = EXCLUDED.roadmap_id, "
                        + "node_id = EXCLUDED.node_id, updated_at = now() "
                        + "RETURNING target_type, target_id, roadmap_id, node_id, body, updated_at")
                .bind("uid", learner.value()).bind("type", target.name()).bind("tid", targetId)
                .bind("rid", roadmapId).bind("nid", nodeId).bind("body", body)
                .map(NoteStoreAdapter::toNote).one();
    }

    @Override
    public Mono<Boolean> delete(LearnerId learner, NoteTarget target, UUID targetId) {
        return db.sql("DELETE FROM notes WHERE user_id = :uid AND target_type = :type "
                        + "AND target_id = :tid RETURNING id")
                .bind("uid", learner.value()).bind("type", target.name()).bind("tid", targetId)
                .map((row, meta) -> row.get("id", UUID.class)).one()
                .map(existing -> Boolean.TRUE)
                .defaultIfEmpty(Boolean.FALSE);
    }

    @Override
    public Flux<Note> findByLearner(LearnerId learner) {
        return db.sql("SELECT target_type, target_id, roadmap_id, node_id, body, updated_at FROM notes "
                        + "WHERE user_id = :uid "
                        + "ORDER BY roadmap_id, node_id, target_type DESC, updated_at DESC")
                .bind("uid", learner.value())
                .map(NoteStoreAdapter::toNote).all();
    }

    @Override
    public Mono<Note> findOne(LearnerId learner, NoteTarget target, UUID targetId) {
        return db.sql("SELECT target_type, target_id, roadmap_id, node_id, body, updated_at FROM notes "
                        + "WHERE user_id = :uid AND target_type = :type AND target_id = :tid")
                .bind("uid", learner.value()).bind("type", target.name()).bind("tid", targetId)
                .map(NoteStoreAdapter::toNote).one();
    }

    private static Note toNote(Readable row) {
        OffsetDateTime updated = row.get("updated_at", OffsetDateTime.class);
        return new Note(
                NoteTarget.valueOf(row.get("target_type", String.class)),
                row.get("target_id", UUID.class),
                row.get("roadmap_id", UUID.class),
                row.get("node_id", UUID.class),
                row.get("body", String.class),
                updated != null ? updated.toInstant() : null);
    }
}
