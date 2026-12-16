package dev.skillforge.app.inventory.config;

import dev.skillforge.app.inventory.application.GetParcoursInventoryService;
import dev.skillforge.app.inventory.domain.GetParcoursInventoryUseCase;
import dev.skillforge.catalogue.domain.port.in.GetCertificationUseCase;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.challenge.domain.port.in.GetChallengeInventoryUseCase;
import dev.skillforge.evaluation.domain.port.in.GetEvaluationInventoryUseCase;
import dev.skillforge.lab.domain.port.in.GetLabInventoryUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage de l'inventaire des évaluations (SF-99a, couche d'assemblage cross-contexte). */
@Configuration
public class InventoryConfig {

    @Bean
    GetParcoursInventoryUseCase getParcoursInventoryUseCase(
            GetRoadmapGraphUseCase getRoadmapGraph,
            GetCertificationUseCase getCertification,
            GetEvaluationInventoryUseCase evaluation,
            GetChallengeInventoryUseCase challenge,
            GetLabInventoryUseCase lab) {
        return new GetParcoursInventoryService(
                getRoadmapGraph, getCertification, evaluation, challenge, lab);
    }
}
