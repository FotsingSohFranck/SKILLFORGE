package dev.skillforge.iam.domain.port.out;

import dev.skillforge.iam.domain.model.UserId;
import reactor.core.publisher.Mono;

/**
 * Port sortant : efface toute la progression d'un utilisateur (données réparties sur plusieurs
 * contextes). L'implémentation est responsable de l'atomicité de l'opération.
 */
public interface LearnerProgressionResetPort {

    Mono<Void> resetFor(UserId id);
}
