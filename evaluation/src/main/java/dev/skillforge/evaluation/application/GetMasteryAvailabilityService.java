package dev.skillforge.evaluation.application;

import dev.skillforge.evaluation.domain.port.in.GetMasteryAvailabilityUseCase;
import dev.skillforge.evaluation.domain.port.out.MasteryTestRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Disponibilité d'une épreuve de maîtrise pour un nœud (SF-95e) : délègue au repository. */
public class GetMasteryAvailabilityService implements GetMasteryAvailabilityUseCase {

    private final MasteryTestRepository tests;

    public GetMasteryAvailabilityService(MasteryTestRepository tests) {
        this.tests = tests;
    }

    @Override
    public Mono<Boolean> isAvailable(UUID nodeId) {
        return tests.existsByNode(nodeId);
    }
}
