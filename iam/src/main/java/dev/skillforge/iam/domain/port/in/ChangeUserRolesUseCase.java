package dev.skillforge.iam.domain.port.in;

import dev.skillforge.iam.domain.model.RoleCode;
import dev.skillforge.iam.domain.model.User;
import dev.skillforge.iam.domain.model.UserId;
import reactor.core.publisher.Mono;

import java.util.Set;

/** Remplacer les rôles d'un utilisateur (administration). */
public interface ChangeUserRolesUseCase {

    /**
     * @param actingUserId administrateur à l'origine de l'action (pour les garde-fous anti
     *                     auto-rétrogradation et « dernier administrateur »)
     */
    Mono<User> changeRoles(UserId actingUserId, UserId id, Set<RoleCode> roles);
}
