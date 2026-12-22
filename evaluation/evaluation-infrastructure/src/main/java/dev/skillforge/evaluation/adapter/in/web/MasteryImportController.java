package dev.skillforge.evaluation.adapter.in.web;

import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.evaluation.domain.port.in.IngestMasteryUseCase;
import dev.skillforge.evaluation.domain.port.in.MasteryImport;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

/** Ingestion d'une épreuve de maîtrise (pivot). Réservé INSTRUCTOR/ADMIN (SecurityWebFilterChain). */
@RestController
@RequestMapping("/api/v1/mastery")
public class MasteryImportController {

    private final IngestMasteryUseCase ingest;

    public MasteryImportController(IngestMasteryUseCase ingest) {
        this.ingest = ingest;
    }

    @PostMapping("/import")
    public Mono<ResponseEntity<ApiResponse<Map<String, Object>>>> importMastery(@RequestBody MasteryImport pivot) {
        return ingest.ingest(pivot)
                .map(id -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ApiResponse.ok(Map.of("masteryId", id))));
    }
}
