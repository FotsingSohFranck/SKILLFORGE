package dev.skillforge.app.importing.adapter.in.web;

import dev.skillforge.app.importing.domain.ImportParcoursUseCase;
import dev.skillforge.app.importing.domain.ImportReport;
import dev.skillforge.app.importing.domain.ParcoursBundle;
import dev.skillforge.common.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Adaptateur entrant : import d'un parcours complet via l'UI admin.
 * Réservé ADMIN (règle {@code /api/v1/admin/**} dans la SecurityWebFilterChain de l'iam).
 * Renvoie toujours 200 avec le rapport ; les échecs par ressource y figurent.
 */
@RestController
@RequestMapping("/api/v1/admin/import")
public class ImportController {

    private final ImportParcoursUseCase importParcours;

    public ImportController(ImportParcoursUseCase importParcours) {
        this.importParcours = importParcours;
    }

    @PostMapping("/parcours")
    public Mono<ResponseEntity<ApiResponse<ImportReport>>> importParcours(@RequestBody ParcoursBundle bundle) {
        return importParcours.importParcours(bundle)
                .map(report -> ResponseEntity.ok(ApiResponse.ok(report)));
    }
}
