package dev.skillforge.iam.adapter.out.persistence;

import dev.skillforge.iam.domain.model.UserId;
import dev.skillforge.iam.domain.port.out.LearnerProgressionResetPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Efface toute la progression d'un utilisateur, de façon atomique (SF-97d-2).
 *
 * <p>On supprime seulement les lignes « racines » par utilisateur ; les détails tombent par
 * {@code ON DELETE CASCADE} : {@code enrollments} → node_progress / lesson_progress,
 * {@code attempts} → attempt_answers, {@code exam_attempts} → exam_domain_results,
 * {@code challenge_attempts} → challenge_decisions. Conserve compte, rôles, profil, notes et
 * favoris.
 *
 * <p><b>Dette archi (assumée)</b> : écrit directement dans les tables d'autres contextes bornés
 * (apprentissage, gamification, evaluation, challenge) au lieu de passer par un port d'effacement
 * exposé par chacun. Choix produit pour rester proportionné à une action d'administration ; même
 * esprit que le reporting SF-97b. Tracé dans BACKLOG.md (SF-97d-2).
 */
@Component
public class LearnerProgressionResetAdapter implements LearnerProgressionResetPort {

    /** Tables racines (colonne porteuse de l'utilisateur) effacées pour une remise à zéro complète. */
    private static final String[][] DELETES = {
            {"enrollments", "user_id"},        // → node_progress, lesson_progress
            {"streaks", "user_id"},
            {"xp_ledger", "user_id"},
            {"earned_badges", "user_id"},
            {"attempts", "user_id"},           // → attempt_answers
            {"exam_attempts", "user_id"},      // → exam_domain_results
            {"mastery_attempts", "learner_id"},
            {"practical_attempts", "user_id"},
            {"challenge_attempts", "learner_id"}, // → challenge_decisions
    };

    private final DatabaseClient db;

    public LearnerProgressionResetAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    @Transactional
    public Mono<Void> resetFor(UserId id) {
        UUID user = id.value();
        Mono<Void> chain = Mono.empty();
        for (String[] table : DELETES) {
            String sql = "DELETE FROM " + table[0] + " WHERE " + table[1] + " = :user";
            chain = chain.then(db.sql(sql).bind("user", user).fetch().rowsUpdated().then());
        }
        return chain;
    }
}
