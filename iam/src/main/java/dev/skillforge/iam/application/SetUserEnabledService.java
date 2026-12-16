package dev.skillforge.iam.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.common.error.NotFoundException;
import dev.skillforge.iam.domain.model.RoleCode;
import dev.skillforge.iam.domain.model.User;
import dev.skillforge.iam.domain.model.UserId;
import dev.skillforge.iam.domain.port.in.SetUserEnabledUseCase;
import dev.skillforge.iam.domain.port.out.UserRepository;
import reactor.core.publisher.Mono;

public class SetUserEnabledService implements SetUserEnabledUseCase {

    private final UserRepository users;

    public SetUserEnabledService(UserRepository users) {
        this.users = users;
    }

    @Override
    public Mono<User> setEnabled(UserId actingUserId, UserId id, boolean enabled) {
        return users.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException(
                        "USER_NOT_FOUND", "Utilisateur introuvable : " + id.value())))
                .flatMap(user -> guard(actingUserId, user, enabled)
                        .then(users.setEnabled(id, enabled))
                        .then(users.findById(id)));
    }

    /**
     * Désactivation : interdite sur son propre compte, et interdite si elle retirerait le dernier
     * administrateur actif (sinon plus personne ne pourrait administrer la plateforme).
     */
    private Mono<Void> guard(UserId actingUserId, User target, boolean enabled) {
        if (enabled || !target.enabled()) {
            // Activation, ou cible déjà désactivée : aucun risque de verrouillage.
            return Mono.empty();
        }
        if (target.id().equals(actingUserId)) {
            return Mono.error(new BusinessRuleException(
                    "SELF_DISABLE", "Vous ne pouvez pas désactiver votre propre compte."));
        }
        if (!target.roles().contains(RoleCode.ADMIN)) {
            return Mono.empty();
        }
        return users.countEnabledAdmins().flatMap(count -> count <= 1
                ? Mono.error(new BusinessRuleException(
                        "LAST_ADMIN", "Impossible de désactiver le dernier administrateur actif."))
                : Mono.empty());
    }
}
