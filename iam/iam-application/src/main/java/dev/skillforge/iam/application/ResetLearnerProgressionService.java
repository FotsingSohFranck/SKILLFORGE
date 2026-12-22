package dev.skillforge.iam.application;

import dev.skillforge.common.error.NotFoundException;
import dev.skillforge.iam.domain.model.UserId;
import dev.skillforge.iam.domain.port.in.ResetLearnerProgressionUseCase;
import dev.skillforge.iam.domain.port.out.LearnerProgressionResetPort;
import dev.skillforge.iam.domain.port.out.UserRepository;
import reactor.core.publisher.Mono;

public class ResetLearnerProgressionService implements ResetLearnerProgressionUseCase {

    private final UserRepository users;
    private final LearnerProgressionResetPort reset;

    public ResetLearnerProgressionService(UserRepository users, LearnerProgressionResetPort reset) {
        this.users = users;
        this.reset = reset;
    }

    @Override
    public Mono<Void> reset(UserId id) {
        return users.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException(
                        "USER_NOT_FOUND", "Utilisateur introuvable : " + id.value())))
                .flatMap(user -> reset.resetFor(id));
    }
}
