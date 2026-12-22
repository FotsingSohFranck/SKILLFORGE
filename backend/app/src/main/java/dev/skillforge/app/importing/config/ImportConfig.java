package dev.skillforge.app.importing.config;

import dev.skillforge.app.importing.application.ImportParcoursService;
import dev.skillforge.app.importing.domain.ImportParcoursUseCase;
import dev.skillforge.catalogue.domain.port.in.GetCertificationUseCase;
import dev.skillforge.catalogue.domain.port.in.GetRoadmapGraphUseCase;
import dev.skillforge.catalogue.domain.port.in.IngestRoadmapUseCase;
import dev.skillforge.challenge.domain.port.in.ImportScenarioUseCase;
import dev.skillforge.contenu.domain.port.in.IngestNodeContentUseCase;
import dev.skillforge.contenu.domain.port.in.ListNodeLessonsUseCase;
import dev.skillforge.evaluation.domain.port.in.GetQuizUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestChallengeUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestExamUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestMasteryUseCase;
import dev.skillforge.evaluation.domain.port.in.IngestQuizUseCase;
import dev.skillforge.lab.domain.port.in.ImportPracticalTaskUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage de l'orchestrateur d'import (couche d'assemblage). */
@Configuration
public class ImportConfig {

    @Bean
    ImportParcoursUseCase importParcoursUseCase(
            IngestRoadmapUseCase ingestRoadmap,
            GetRoadmapGraphUseCase getRoadmapGraph,
            IngestNodeContentUseCase ingestNodeContent,
            ListNodeLessonsUseCase listNodeLessons,
            IngestQuizUseCase ingestQuiz,
            IngestChallengeUseCase ingestChallenge,
            ImportScenarioUseCase importScenario,
            IngestMasteryUseCase ingestMastery,
            ImportPracticalTaskUseCase importPractical,
            GetCertificationUseCase getCertification,
            GetQuizUseCase getQuiz,
            IngestExamUseCase ingestExam) {
        return new ImportParcoursService(
                ingestRoadmap, getRoadmapGraph, ingestNodeContent, listNodeLessons, ingestQuiz,
                ingestChallenge, importScenario, ingestMastery, importPractical,
                getCertification, getQuiz, ingestExam);
    }
}
