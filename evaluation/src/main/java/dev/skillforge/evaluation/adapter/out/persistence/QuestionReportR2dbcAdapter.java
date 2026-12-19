package dev.skillforge.evaluation.adapter.out.persistence;

import dev.skillforge.evaluation.domain.moderation.QuestionReportView;
import dev.skillforge.evaluation.domain.port.out.QuestionReportStore;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Adaptateur R2DBC des signalements de questions (SF-101c). La projection de modération joint la
 * question, le quiz et (jointure de lecture assumée vers iam) le nom du signaleur.
 */
@Component
public class QuestionReportR2dbcAdapter implements QuestionReportStore {

    private static final String VIEW_SELECT = """
            SELECT qr.id AS id, qr.question_id AS question_id, q.prompt AS question_prompt,
                   z.title AS quiz_title, coalesce(u.display_name, 'Apprenant') AS reporter_name,
                   qr.reason AS reason, qr.status AS status, qr.created_at AS created_at
            FROM question_reports qr
            JOIN questions q ON q.id = qr.question_id
            JOIN quizzes z ON z.id = q.quiz_id
            LEFT JOIN users u ON u.id = qr.reporter_id
            """;

    private final DatabaseClient db;

    public QuestionReportR2dbcAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<UUID> create(UUID questionId, UUID reporterId, String reason) {
        return db.sql("INSERT INTO question_reports(question_id, reporter_id, reason) "
                        + "VALUES (:questionId, :reporterId, :reason) RETURNING id")
                .bind("questionId", questionId)
                .bind("reporterId", reporterId)
                .bind("reason", reason)
                .map((row, meta) -> row.get("id", UUID.class))
                .one();
    }

    @Override
    public Flux<QuestionReportView> listByStatus(String status) {
        if (status == null) {
            return db.sql(VIEW_SELECT + " ORDER BY qr.created_at DESC LIMIT 200")
                    .map((row, meta) -> map(row)).all();
        }
        return db.sql(VIEW_SELECT + " WHERE qr.status = :status ORDER BY qr.created_at DESC LIMIT 200")
                .bind("status", status)
                .map((row, meta) -> map(row)).all();
    }

    @Override
    public Mono<QuestionReportView> updateStatus(UUID id, String status, UUID resolverId) {
        return db.sql("UPDATE question_reports SET status = :status, resolved_at = now(), "
                        + "resolver_id = :resolverId WHERE id = :id")
                .bind("status", status)
                .bind("resolverId", resolverId)
                .bind("id", id)
                .fetch().rowsUpdated()
                .flatMap(updated -> db.sql(VIEW_SELECT + " WHERE qr.id = :id")
                        .bind("id", id)
                        .map((row, meta) -> map(row))
                        .one());
    }

    private static QuestionReportView map(Readable row) {
        return new QuestionReportView(
                row.get("id", UUID.class),
                row.get("question_id", UUID.class),
                row.get("question_prompt", String.class),
                row.get("quiz_title", String.class),
                row.get("reporter_name", String.class),
                row.get("reason", String.class),
                row.get("status", String.class),
                row.get("created_at", OffsetDateTime.class));
    }
}
