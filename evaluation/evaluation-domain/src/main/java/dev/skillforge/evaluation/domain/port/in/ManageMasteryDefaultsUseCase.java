package dev.skillforge.evaluation.domain.port.in;

import dev.skillforge.evaluation.domain.mastery.MasteryDefaults;
import reactor.core.publisher.Mono;

/** Port entrant (admin) : consultation et mise à jour des paramètres par défaut de maîtrise (SF-101b). */
public interface ManageMasteryDefaultsUseCase {

    Mono<MasteryDefaults> get();

    Mono<MasteryDefaults> update(MasteryDefaults defaults);
}
