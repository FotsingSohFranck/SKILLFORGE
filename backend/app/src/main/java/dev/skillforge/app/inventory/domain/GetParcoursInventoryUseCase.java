package dev.skillforge.app.inventory.domain;

import reactor.core.publisher.Mono;

/**
 * Inventaire des évaluations d'un parcours (orchestration cross-contexte, couche d'assemblage).
 * Agrège le graphe du parcours (catalogue) avec les comptes d'évaluations (evaluation), la présence
 * de Final Challenges (challenge) et d'épreuves pratiques (lab). Renvoie un Mono vide si le parcours
 * est introuvable.
 */
public interface GetParcoursInventoryUseCase {

    Mono<InventoryReport> inventory(String slug);
}
