package dev.skillforge.app.inventory.adapter.in.web;

import dev.skillforge.app.inventory.domain.GetParcoursInventoryUseCase;
import dev.skillforge.app.inventory.domain.InventoryReport;
import dev.skillforge.common.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Adaptateur entrant : inventaire des évaluations d'un parcours (SF-99a), pour la supervision admin.
 * Réservé ADMIN (règle {@code /api/v1/admin/**}). 404 si le parcours est introuvable.
 */
@RestController
@RequestMapping("/api/v1/admin/evaluations")
public class InventoryController {

    private final GetParcoursInventoryUseCase inventory;

    public InventoryController(GetParcoursInventoryUseCase inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/inventory")
    public Mono<ResponseEntity<ApiResponse<InventoryReport>>> inventory(@RequestParam("slug") String slug) {
        return inventory.inventory(slug)
                .map(report -> ResponseEntity.ok(ApiResponse.ok(report)))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }
}
