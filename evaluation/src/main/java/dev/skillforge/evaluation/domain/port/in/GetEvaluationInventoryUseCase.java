package dev.skillforge.evaluation.domain.port.in;

import dev.skillforge.evaluation.domain.model.EvaluationInventory.ExamInventory;
import dev.skillforge.evaluation.domain.model.EvaluationInventory.NodeEvalCount;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/**
 * Lecture de l'inventaire des évaluations (SF-99a) : comptes par nœud et examens par certification.
 * Projection read-only destinée à la supervision admin.
 */
public interface GetEvaluationInventoryUseCase {

    /** Comptes (quiz, questions, maîtrise, défis de code) pour chaque nœud fourni. */
    Flux<NodeEvalCount> countByNodes(Collection<UUID> nodeIds);

    /** Examens blancs d'une certification (vide si la certification n'en a aucun). */
    Flux<ExamInventory> examsByCertification(UUID certificationId);
}
