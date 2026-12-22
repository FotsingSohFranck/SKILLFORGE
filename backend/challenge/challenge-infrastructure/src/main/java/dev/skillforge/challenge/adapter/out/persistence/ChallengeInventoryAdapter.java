package dev.skillforge.challenge.adapter.out.persistence;

import dev.skillforge.challenge.domain.port.out.ChallengeInventoryRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Lecture des nœuds disposant d'un Final Challenge (SF-99a). */
@Component
public class ChallengeInventoryAdapter implements ChallengeInventoryRepository {

    private final DatabaseClient db;

    public ChallengeInventoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<UUID> nodesWithScenario(Collection<UUID> nodeIds) {
        UUID[] ids = nodeIds.toArray(new UUID[0]);
        return db.sql("SELECT DISTINCT node_id FROM challenge_scenarios WHERE node_id = ANY(:ids)")
                .bind("ids", ids)
                .map((row, meta) -> row.get("node_id", UUID.class))
                .all();
    }
}
