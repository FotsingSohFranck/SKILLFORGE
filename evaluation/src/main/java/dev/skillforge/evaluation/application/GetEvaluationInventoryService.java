package dev.skillforge.evaluation.application;

import dev.skillforge.evaluation.domain.model.EvaluationInventory.ExamInventory;
import dev.skillforge.evaluation.domain.model.EvaluationInventory.NodeEvalCount;
import dev.skillforge.evaluation.domain.port.in.GetEvaluationInventoryUseCase;
import dev.skillforge.evaluation.domain.port.out.EvaluationInventoryRepository;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.UUID;

/** Inventaire des évaluations : délègue au port de lecture. */
public class GetEvaluationInventoryService implements GetEvaluationInventoryUseCase {

    private final EvaluationInventoryRepository repository;

    public GetEvaluationInventoryService(EvaluationInventoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public Flux<NodeEvalCount> countByNodes(Collection<UUID> nodeIds) {
        if (nodeIds == null || nodeIds.isEmpty()) {
            return Flux.empty();
        }
        return repository.countByNodes(nodeIds);
    }

    @Override
    public Flux<ExamInventory> examsByCertification(UUID certificationId) {
        if (certificationId == null) {
            return Flux.empty();
        }
        return repository.examsByCertification(certificationId);
    }
}
