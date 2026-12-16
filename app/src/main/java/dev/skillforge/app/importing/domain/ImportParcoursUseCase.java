package dev.skillforge.app.importing.domain;

import reactor.core.publisher.Mono;

/**
 * Importer un parcours complet à partir de son bundle authoré (orchestration cross-contexte).
 * Résout les références (slugs, refs) en UUID puis délègue aux use cases d'import de chaque
 * contexte. Renvoie toujours un rapport ; les échecs par ressource y sont consignés.
 */
public interface ImportParcoursUseCase {
    Mono<ImportReport> importParcours(ParcoursBundle bundle);
}
