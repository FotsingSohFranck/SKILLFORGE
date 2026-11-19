package dev.skillforge.evaluation.domain.port.in;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Ingestion d'une épreuve de maîtrise (banque de questions) pour un nœud. */
public interface IngestMasteryUseCase {
    Mono<UUID> ingest(MasteryImport pivot);
}
