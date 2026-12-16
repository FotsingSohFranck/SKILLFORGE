package dev.skillforge.analytics.adapter.out.persistence;

import dev.skillforge.analytics.domain.model.PlatformStats;
import dev.skillforge.analytics.domain.port.out.PlatformStatsPort;
import io.r2dbc.spi.Row;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Adaptateur de reporting (SF-97b) : agrège les compteurs globaux via des {@code COUNT(*)}
 * en lecture seule, sur une unique requête.
 *
 * <p><b>Dette assumée</b> : lit directement les tables d'autres contextes bornés (users, roadmaps,
 * nodes, lessons, questions, exam_questions, mastery_tests, challenge_scenarios) au lieu de passer
 * par des ports d'agrégation exposés par chaque contexte (cf. docs/ARCHITECTURE.md §analytics et
 * le précédent {@code LearningCatalogAdapter}). Décision produit tracée dans BACKLOG.md (SF-97b).
 */
@Component
public class PlatformStatsR2dbcAdapter implements PlatformStatsPort {

    private static final String SQL = """
            SELECT
              (SELECT count(*) FROM users)        AS users_total,
              (SELECT count(*) FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                 WHERE r.code = 'LEARNER')        AS learners,
              (SELECT count(*) FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                 WHERE r.code = 'INSTRUCTOR')     AS instructors,
              (SELECT count(*) FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                 WHERE r.code = 'ADMIN')          AS admins,
              (SELECT count(*) FROM roadmaps)             AS roadmaps,
              (SELECT count(*) FROM nodes)                AS nodes,
              (SELECT count(*) FROM lessons)              AS lessons,
              (SELECT count(*) FROM questions)            AS quiz_questions,
              (SELECT count(*) FROM exam_questions)       AS exam_questions,
              (SELECT count(*) FROM mastery_tests)        AS mastery_banks,
              (SELECT count(*) FROM challenge_scenarios)  AS final_challenges
            """;

    private final DatabaseClient db;

    public PlatformStatsR2dbcAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<PlatformStats> loadStats() {
        return db.sql(SQL).map((row, meta) -> mapRow(row)).one();
    }

    private static PlatformStats mapRow(Row row) {
        return new PlatformStats(
                count(row, "users_total"),
                count(row, "learners"),
                count(row, "instructors"),
                count(row, "admins"),
                count(row, "roadmaps"),
                count(row, "nodes"),
                count(row, "lessons"),
                count(row, "quiz_questions"),
                count(row, "exam_questions"),
                count(row, "mastery_banks"),
                count(row, "final_challenges"));
    }

    private static long count(Row row, String column) {
        Long value = row.get(column, Long.class);
        return value == null ? 0L : value;
    }
}
