package dev.skillforge.iam.domain.port.in;

import dev.skillforge.iam.domain.model.User;
import dev.skillforge.iam.domain.model.UserId;
import reactor.core.publisher.Mono;

/** Activer / désactiver un utilisateur (administration). */
public interface SetUserEnabledUseCase {

    /**
     * @param actingUserId administrateur à l'origine de l'action (pour les garde-fous anti
     *                     auto-désactivation et « dernier administrateur »)
     */
    Mono<User> setEnabled(UserId actingUserId, UserId id, boolean enabled);
}
