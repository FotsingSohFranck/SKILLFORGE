package dev.skillforge.evaluation.application;

import dev.skillforge.evaluation.domain.mastery.MasteryDefaults;
import dev.skillforge.evaluation.domain.port.in.ManageMasteryDefaultsUseCase;
import dev.skillforge.evaluation.domain.port.out.MasteryDefaultsStore;
import reactor.core.publisher.Mono;

/**
 * Service applicatif (admin) des paramètres par défaut de maîtrise (SF-101b). La validation des
 * bornes est portée par le value object {@link MasteryDefaults} (construit avant l'écriture).
 */
public class ManageMasteryDefaultsService implements ManageMasteryDefaultsUseCase {

    private final MasteryDefaultsStore store;

    public ManageMasteryDefaultsService(MasteryDefaultsStore store) {
        this.store = store;
    }

    @Override
    public Mono<MasteryDefaults> get() {
        return store.get();
    }

    @Override
    public Mono<MasteryDefaults> update(MasteryDefaults defaults) {
        return store.save(defaults);
    }
}
