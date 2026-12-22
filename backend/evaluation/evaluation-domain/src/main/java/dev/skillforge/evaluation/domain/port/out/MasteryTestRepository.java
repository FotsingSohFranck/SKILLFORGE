package dev.skillforge.evaluation.domain.port.out;

import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port sortant : chargement d'une épreuve de maîtrise. */
public interface MasteryTestRepository {
    Mono<MasteryTest> findByNode(UUID nodeId);

    Mono<MasteryTest> findById(UUID testId);

    /** Vrai si une banque de maîtrise existe pour ce nœud (SF-95e : gating du bouton). */
    Mono<Boolean> existsByNode(UUID nodeId);
}
