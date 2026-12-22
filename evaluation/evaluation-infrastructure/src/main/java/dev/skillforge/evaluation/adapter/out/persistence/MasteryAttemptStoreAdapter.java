package dev.skillforge.evaluation.adapter.out.persistence;

import dev.skillforge.evaluation.domain.mastery.MasteryAttemptRecord;
import dev.skillforge.evaluation.domain.mastery.MasteryEvent;
import dev.skillforge.evaluation.domain.mastery.MasteryStatus;
import dev.skillforge.evaluation.domain.port.out.MasteryAttemptStore;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Adaptateur R2DBC des tentatives de maîtrise : journal des réponses stocké en {@code jsonb}
 * (remplacé en bloc à chaque réponse ; file formative mono-apprenant).
 */
@Component
public class MasteryAttemptStoreAdapter implements MasteryAttemptStore {

    private final DatabaseClient db;

    public MasteryAttemptStoreAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<MasteryAttemptRecord> create(UUID testId, UUID learnerId) {
        return db.sql("""
                        INSERT INTO mastery_attempts(test_id, learner_id, status, events)
                        VALUES (:test, :learner, 'IN_PROGRESS', '[]'::jsonb)
                        RETURNING id
                        """)
                .bind("test", testId)
                .bind("learner", learnerId)
                .map((row, meta) -> row.get("id", UUID.class))
                .one()
                .map(id -> new MasteryAttemptRecord(id, testId, learnerId, MasteryStatus.IN_PROGRESS, List.of()));
    }

    @Override
    public Mono<MasteryAttemptRecord> findOwned(UUID attemptId, UUID learnerId) {
        return db.sql("""
                        SELECT id, test_id, learner_id, status, events::text AS events
                        FROM mastery_attempts WHERE id = :id AND learner_id = :learner
                        """)
                .bind("id", attemptId)
                .bind("learner", learnerId)
                .map((row, meta) -> new MasteryAttemptRecord(
                        row.get("id", UUID.class),
                        row.get("test_id", UUID.class),
                        row.get("learner_id", UUID.class),
                        MasteryStatus.valueOf(row.get("status", String.class)),
                        MasteryJson.readEvents(row.get("events", String.class))))
                .one();
    }

    @Override
    public Mono<Void> update(UUID attemptId, List<MasteryEvent> events, MasteryStatus status, boolean finished) {
        return db.sql("""
                        UPDATE mastery_attempts
                        SET events = CAST(:events AS jsonb), status = :status,
                            finished_at = CASE WHEN :finished THEN now() ELSE finished_at END
                        WHERE id = :id
                        """)
                .bind("id", attemptId)
                .bind("events", MasteryJson.write(events))
                .bind("status", status.name())
                .bind("finished", finished)
                .fetch().rowsUpdated().then();
    }
}
