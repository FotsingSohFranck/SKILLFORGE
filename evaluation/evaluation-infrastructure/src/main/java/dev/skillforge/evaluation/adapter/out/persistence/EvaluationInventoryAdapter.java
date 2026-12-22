package dev.skillforge.evaluation.adapter.out.persistence;

import dev.skillforge.evaluation.domain.model.EvaluationInventory.ExamInventory;
import dev.skillforge.evaluation.domain.model.EvaluationInventory.NodeEvalCount;
import dev.skillforge.evaluation.domain.port.out.EvaluationInventoryRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/**
 * Lecture des comptes d'évaluations via requêtes agrégées (SF-99a). Une seule requête pilotée par
 * {@code unnest(:ids)} renvoie une ligne par nœud (comptes à zéro inclus) ; les examens sont comptés
 * par jointure sur {@code exam_questions}.
 */
@Component
public class EvaluationInventoryAdapter implements EvaluationInventoryRepository {

    private final DatabaseClient db;

    public EvaluationInventoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<NodeEvalCount> countByNodes(Collection<UUID> nodeIds) {
        UUID[] ids = nodeIds.toArray(new UUID[0]);
        return db.sql("""
                        SELECT n AS node_id,
                               (SELECT count(*) FROM quizzes q WHERE q.node_id = n) AS quizzes,
                               (SELECT count(*) FROM questions qq
                                  JOIN quizzes q ON q.id = qq.quiz_id WHERE q.node_id = n) AS quiz_questions,
                               (SELECT count(*) FROM mastery_tests m WHERE m.node_id = n) AS mastery_tests,
                               (SELECT coalesce(sum(jsonb_array_length(m.payload -> 'competencies')), 0)
                                  FROM mastery_tests m WHERE m.node_id = n) AS competencies,
                               (SELECT count(*) FROM code_challenges c WHERE c.node_id = n) AS code_challenges
                        FROM unnest(:ids) AS n
                        """)
                .bind("ids", ids)
                .map((row, meta) -> new NodeEvalCount(
                        row.get("node_id", UUID.class),
                        intOr(row.get("quizzes", Long.class)),
                        intOr(row.get("quiz_questions", Long.class)),
                        intOr(row.get("mastery_tests", Long.class)),
                        intOr(row.get("competencies", Long.class)),
                        intOr(row.get("code_challenges", Long.class))))
                .all();
    }

    @Override
    public Flux<ExamInventory> examsByCertification(UUID certificationId) {
        return db.sql("""
                        SELECT me.id AS id, me.title AS title, count(eq.id) AS questions
                        FROM mock_exams me
                        LEFT JOIN exam_questions eq ON eq.mock_exam_id = me.id
                        WHERE me.certification_id = :certId
                        GROUP BY me.id, me.title
                        ORDER BY me.title
                        """)
                .bind("certId", certificationId)
                .map((row, meta) -> new ExamInventory(
                        row.get("id", UUID.class),
                        row.get("title", String.class),
                        intOr(row.get("questions", Long.class))))
                .all();
    }

    private static int intOr(Long value) {
        return value == null ? 0 : value.intValue();
    }
}
