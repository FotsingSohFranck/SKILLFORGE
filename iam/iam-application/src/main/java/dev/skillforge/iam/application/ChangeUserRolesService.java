package dev.skillforge.iam.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.common.error.NotFoundException;
import dev.skillforge.iam.domain.model.RoleCode;
import dev.skillforge.iam.domain.model.User;
import dev.skillforge.iam.domain.model.UserId;
import dev.skillforge.iam.domain.port.in.ChangeUserRolesUseCase;
import dev.skillforge.iam.domain.port.out.UserRepository;
import reactor.core.publisher.Mono;

import java.util.Set;

public class ChangeUserRolesService implements ChangeUserRolesUseCase {

    private final UserRepository users;

    public ChangeUserRolesService(UserRepository users) {
        this.users = users;
    }

    @Override
    public Mono<User> changeRoles(UserId actingUserId, UserId id, Set<RoleCode> roles) {
        if (roles == null || roles.isEmpty()) {
            return Mono.error(new BusinessRuleException(
                    "EMPTY_ROLES", "Un utilisateur doit avoir au moins un rôle."));
        }
        return users.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException(
                        "USER_NOT_FOUND", "Utilisateur introuvable : " + id.value())))
                .flatMap(user -> guard(actingUserId, user, roles)
                        .then(users.replaceRoles(id, roles))
                        .then(users.findById(id)));
    }

    /**
     * Retrait du rôle ADMIN : interdit sur son propre compte (anti auto-rétrogradation) et
     * interdit s'il retirerait le dernier administrateur actif (verrouillage de la plateforme).
     */
    private Mono<Void> guard(UserId actingUserId, User target, Set<RoleCode> roles) {
        boolean removingAdmin = target.roles().contains(RoleCode.ADMIN)
                && !roles.contains(RoleCode.ADMIN);
        if (!removingAdmin) {
            return Mono.empty();
        }
        if (target.id().equals(actingUserId)) {
            return Mono.error(new BusinessRuleException(
                    "SELF_DEMOTE", "Vous ne pouvez pas retirer votre propre rôle Admin."));
        }
        if (!target.enabled()) {
            // Un admin déjà désactivé ne compte pas comme administrateur actif.
            return Mono.empty();
        }
        return users.countEnabledAdmins().flatMap(count -> count <= 1
                ? Mono.error(new BusinessRuleException(
                        "LAST_ADMIN", "Impossible de retirer le rôle du dernier administrateur actif."))
                : Mono.empty());
    }
}
