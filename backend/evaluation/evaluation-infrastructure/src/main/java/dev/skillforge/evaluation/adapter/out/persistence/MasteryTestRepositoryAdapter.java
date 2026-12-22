package dev.skillforge.evaluation.adapter.out.persistence;

import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.port.out.MasteryTestRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adaptateur R2DBC : chargement d'une épreuve de maîtrise. Le payload {@code jsonb} est désérialisé
 * en {@link MasteryTest} puis l'{@code id} (clé de ligne) est réinjecté — la clé fait foi en base.
 */
@Component
public class MasteryTestRepositoryAdapter implements MasteryTestRepository {

    private final DatabaseClient db;

    public MasteryTestRepositoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<MasteryTest> findByNode(UUID nodeId) {
        return load("WHERE node_id = :key", nodeId);
    }

    @Override
    public Mono<MasteryTest> findById(UUID testId) {
        return load("WHERE id = :key", testId);
    }

    @Override
    public Mono<Boolean> existsByNode(UUID nodeId) {
        return db.sql("SELECT EXISTS(SELECT 1 FROM mastery_tests WHERE node_id = :key) AS present")
                .bind("key", nodeId)
                .map((row, meta) -> Boolean.TRUE.equals(row.get("present", Boolean.class)))
                .one()
                .defaultIfEmpty(false);
    }

    private Mono<MasteryTest> load(String where, UUID key) {
        return db.sql("SELECT id, payload::text AS payload FROM mastery_tests " + where)
                .bind("key", key)
                .map((row, meta) -> {
                    UUID id = row.get("id", UUID.class);
                    MasteryTest parsed = MasteryJson.read(row.get("payload", String.class), MasteryTest.class);
                    return new MasteryTest(id, parsed.nodeId(), parsed.title(), parsed.objective(),
                            parsed.introConcept(), parsed.passTarget(), parsed.masteryPerCompetency(),
                            parsed.remediationBurst(), parsed.maxWrong(), parsed.competencies(),
                            parsed.questions());
                })
                .one();
    }
}
