package dev.skillforge.lab.adapter.out.persistence;

import dev.skillforge.lab.domain.port.out.LabInventoryRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Lecture des nœuds disposant d'une épreuve pratique (SF-99a). */
@Component
public class LabInventoryAdapter implements LabInventoryRepository {

    private final DatabaseClient db;

    public LabInventoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<UUID> nodesWithPractical(Collection<UUID> nodeIds) {
        UUID[] ids = nodeIds.toArray(new UUID[0]);
        return db.sql("SELECT DISTINCT node_id FROM practical_tasks WHERE node_id = ANY(:ids)")
                .bind("ids", ids)
                .map((row, meta) -> row.get("node_id", UUID.class))
                .all();
    }
}
