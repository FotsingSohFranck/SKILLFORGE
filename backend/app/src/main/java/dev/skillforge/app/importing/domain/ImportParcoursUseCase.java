package dev.skillforge.app.importing.domain;

import reactor.core.publisher.Mono;

/**
 * Importer un parcours complet à partir de son bundle authoré (orchestration cross-contexte).
 * Résout les références (slugs, refs) en UUID puis délègue aux use cases d'import de chaque
 * contexte. Renvoie toujours un rapport ; les échecs par ressource y sont consignés.
 */
public interface ImportParcoursUseCase {
    Mono<ImportReport> importParcours(ParcoursBundle bundle);

    /**
     * Valide un bundle <em>sans rien écrire en base</em> (dry-run) : cohérence inter-ressources,
     * graphes et typographie. Renvoie un rapport ({@code imported} = ressources valides,
     * {@code failed} = problèmes détectés). Aucun effet de bord.
     */
    Mono<ImportReport> validate(ParcoursBundle bundle);
}
