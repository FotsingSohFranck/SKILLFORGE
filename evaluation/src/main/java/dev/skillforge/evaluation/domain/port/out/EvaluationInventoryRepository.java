package dev.skillforge.evaluation.domain.port.out;

import dev.skillforge.evaluation.domain.model.EvaluationInventory.ExamInventory;
import dev.skillforge.evaluation.domain.model.EvaluationInventory.NodeEvalCount;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Port de lecture des comptes d'évaluations (SF-99a). */
public interface EvaluationInventoryRepository {

    Flux<NodeEvalCount> countByNodes(Collection<UUID> nodeIds);

    Flux<ExamInventory> examsByCertification(UUID certificationId);
}
