package dev.skillforge.app.audit.adapter.out.persistence;

import dev.skillforge.app.audit.domain.AdminAuditEntry;
import dev.skillforge.app.audit.domain.AdminAuditPort;
import io.r2dbc.spi.Row;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Persistance R2DBC du journal d'audit admin (SF-101) : insertion append-only et lecture récente. */
@Component
public class AdminAuditR2dbcAdapter implements AdminAuditPort {

    private static final String INSERT_SQL = """
            INSERT INTO admin_audit_log (actor_id, method, path, status)
            VALUES (:actorId, :method, :path, :status)
            """;

    private static final String RECENT_SQL = """
            SELECT a.created_at AS created_at, a.method AS method, a.path AS path, a.status AS status,
                   u.email AS actor_email, u.display_name AS actor_name
            FROM admin_audit_log a
            LEFT JOIN users u ON u.id = a.actor_id
            ORDER BY a.created_at DESC
            LIMIT :limit
            """;

    private final DatabaseClient db;

    public AdminAuditR2dbcAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> record(UUID actorId, String method, String path, int status) {
        DatabaseClient.GenericExecuteSpec spec = db.sql(INSERT_SQL)
                .bind("method", method)
                .bind("path", path)
                .bind("status", status);
        spec = actorId != null ? spec.bind("actorId", actorId) : spec.bindNull("actorId", UUID.class);
        return spec.fetch().rowsUpdated().then();
    }

    @Override
    public Flux<AdminAuditEntry> recent(int limit) {
        return db.sql(RECENT_SQL)
                .bind("limit", limit)
                .map((row, meta) -> mapRow(row))
                .all();
    }

    private static AdminAuditEntry mapRow(Row row) {
        return new AdminAuditEntry(
                row.get("created_at", OffsetDateTime.class),
                row.get("actor_email", String.class),
                row.get("actor_name", String.class),
                row.get("method", String.class),
                row.get("path", String.class),
                intValue(row));
    }

    private static int intValue(Row row) {
        Integer value = row.get("status", Integer.class);
        return value == null ? 0 : value;
    }
}
