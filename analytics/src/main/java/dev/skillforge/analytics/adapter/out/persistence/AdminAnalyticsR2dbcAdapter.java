package dev.skillforge.analytics.adapter.out.persistence;

import dev.skillforge.analytics.domain.model.AdminAnalytics.ExamAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.LearnerAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.MostFailedQuestion;
import dev.skillforge.analytics.domain.model.AdminAnalytics.RoadmapAnalytics;
import dev.skillforge.analytics.domain.port.out.AdminAnalyticsPort;
import io.r2dbc.spi.Row;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * Adaptateur de reporting analytique (SF-100) : agrégats par parcours, examen et apprenant via des
 * requêtes {@code GROUP BY} en lecture seule.
 *
 * <p><b>Dette assumée</b> (cf. {@code PlatformStatsR2dbcAdapter}, SF-97b) : lit directement les
 * tables d'autres contextes bornés (roadmaps, enrollments, mock_exams, exam_attempts, users,
 * user_roles, roles, mastery_attempts) plutôt que de passer par des ports d'agrégation. Décision
 * produit tracée (contexte analytics = reporting transverse).
 */
@Component
public class AdminAnalyticsR2dbcAdapter implements AdminAnalyticsPort {

    private static final String ROADMAP_SQL = """
            SELECT r.slug AS slug, r.title AS title, (r.kind = 'CERTIFICATION') AS certification,
                   count(e.id) AS enrollments,
                   coalesce(avg(e.progress_percent), 0)::double precision AS avg_progress,
                   count(e.id) FILTER (WHERE e.progress_percent >= 100) AS completed,
                   count(e.id) FILTER (
                       WHERE e.progress_percent < 100 AND e.last_activity_at < now() - interval '30 days'
                   ) AS dropouts
            FROM roadmaps r
            LEFT JOIN enrollments e ON e.roadmap_id = r.id
            GROUP BY r.id, r.slug, r.title, r.kind, r.position
            ORDER BY enrollments DESC, r.position
            """;

    private static final String EXAM_SQL = """
            SELECT me.title AS title,
                   count(a.id) FILTER (WHERE a.submitted_at IS NOT NULL) AS attempts,
                   count(a.id) FILTER (WHERE a.passed) AS passed,
                   coalesce(avg(a.total_score / nullif(a.max_score, 0) * 100)
                            FILTER (WHERE a.submitted_at IS NOT NULL), 0)::double precision AS avg_score_pct
            FROM mock_exams me
            LEFT JOIN exam_attempts a ON a.mock_exam_id = me.id
            GROUP BY me.id, me.title
            ORDER BY attempts DESC, me.title
            """;

    private static final String LEARNER_SQL = """
            SELECT u.display_name AS display_name,
                   count(DISTINCT e.id) AS enrollments,
                   coalesce(avg(e.progress_percent), 0)::double precision AS avg_progress,
                   (SELECT count(*) FROM mastery_attempts m
                      WHERE m.learner_id = u.id AND m.status = 'PASSED') AS mastery_passed
            FROM users u
            JOIN user_roles ur ON ur.user_id = u.id
            JOIN roles r ON r.id = ur.role_id AND r.code = 'LEARNER'
            LEFT JOIN enrollments e ON e.user_id = u.id
            GROUP BY u.id, u.display_name
            ORDER BY enrollments DESC, u.display_name
            LIMIT 200
            """;

    // Questions de quiz les plus ratées : agrégat des réponses persistées (attempt_answers).
    // On ne retient que les questions ayant au moins 3 réponses pour éviter le bruit statistique.
    private static final String FAILED_QUESTIONS_SQL = """
            SELECT q.prompt AS prompt, z.title AS quiz_title,
                   count(aa.id) AS attempts,
                   count(aa.id) FILTER (WHERE aa.is_correct = false) AS failures
            FROM attempt_answers aa
            JOIN questions q ON q.id = aa.question_id
            JOIN quizzes z ON z.id = q.quiz_id
            GROUP BY q.id, q.prompt, z.title
            HAVING count(aa.id) >= 3
            ORDER BY (count(aa.id) FILTER (WHERE aa.is_correct = false))::double precision
                     / nullif(count(aa.id), 0) DESC, attempts DESC
            LIMIT 20
            """;

    private final DatabaseClient db;

    public AdminAnalyticsR2dbcAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<RoadmapAnalytics> byRoadmap() {
        return db.sql(ROADMAP_SQL).map((row, meta) -> new RoadmapAnalytics(
                row.get("slug", String.class),
                row.get("title", String.class),
                Boolean.TRUE.equals(row.get("certification", Boolean.class)),
                count(row, "enrollments"),
                dbl(row, "avg_progress"),
                count(row, "completed"),
                count(row, "dropouts"))).all();
    }

    @Override
    public Flux<ExamAnalytics> byExam() {
        return db.sql(EXAM_SQL).map((row, meta) -> {
            long attempts = count(row, "attempts");
            long passed = count(row, "passed");
            double passRate = attempts > 0 ? (double) passed / attempts : 0.0;
            return new ExamAnalytics(row.get("title", String.class), attempts, passed, passRate,
                    dbl(row, "avg_score_pct"));
        }).all();
    }

    @Override
    public Flux<LearnerAnalytics> byLearner() {
        return db.sql(LEARNER_SQL).map((row, meta) -> new LearnerAnalytics(
                row.get("display_name", String.class),
                count(row, "enrollments"),
                dbl(row, "avg_progress"),
                count(row, "mastery_passed"))).all();
    }

    @Override
    public Flux<MostFailedQuestion> mostFailedQuestions() {
        return db.sql(FAILED_QUESTIONS_SQL).map((row, meta) -> {
            long attempts = count(row, "attempts");
            long failures = count(row, "failures");
            double failureRate = attempts > 0 ? (double) failures / attempts : 0.0;
            return new MostFailedQuestion(row.get("prompt", String.class),
                    row.get("quiz_title", String.class), attempts, failures, failureRate);
        }).all();
    }

    private static long count(Row row, String column) {
        Long value = row.get(column, Long.class);
        return value == null ? 0L : value;
    }

    private static double dbl(Row row, String column) {
        Double value = row.get(column, Double.class);
        return value == null ? 0.0 : value;
    }
}
