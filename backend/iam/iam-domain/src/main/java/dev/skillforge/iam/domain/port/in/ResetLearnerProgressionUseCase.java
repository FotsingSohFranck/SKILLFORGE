package dev.skillforge.iam.domain.port.in;

import dev.skillforge.iam.domain.model.UserId;
import reactor.core.publisher.Mono;

/**
 * Réinitialiser toute la progression d'un utilisateur (administration, SF-97d-2).
 * Action destructive : efface inscriptions, avancement, séries, XP, badges et toutes les
 * tentatives. Conserve le compte, les rôles, le profil, les notes et les favoris.
 */
public interface ResetLearnerProgressionUseCase {

    Mono<Void> reset(UserId id);
}
