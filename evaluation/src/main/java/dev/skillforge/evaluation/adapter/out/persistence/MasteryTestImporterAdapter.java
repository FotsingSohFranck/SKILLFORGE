package dev.skillforge.evaluation.adapter.out.persistence;

import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.port.out.MasteryTestImporter;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adaptateur R2DBC : upsert idempotent d'une épreuve de maîtrise par nœud. La banque entière
 * (compétences + questions + réglages) est stockée en {@code jsonb} ; la clé reste stable (on
 * conserve l'{@code id} existant sur conflit).
 */
@Component
public class MasteryTestImporterAdapter implements MasteryTestImporter {

    private final DatabaseClient db;

    public MasteryTestImporterAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<UUID> save(MasteryTest test) {
        String payload = MasteryJson.write(test);
        return db.sql("""
                        INSERT INTO mastery_tests(node_id, title, payload)
                        VALUES (:node, :title, CAST(:payload AS jsonb))
                        ON CONFLICT (node_id) DO UPDATE SET
                            title = EXCLUDED.title, payload = EXCLUDED.payload, updated_at = now()
                        RETURNING id
                        """)
                .bind("node", test.nodeId())
                .bind("title", test.title())
                .bind("payload", payload)
                .map((row, meta) -> row.get("id", UUID.class))
                .one();
    }
}
