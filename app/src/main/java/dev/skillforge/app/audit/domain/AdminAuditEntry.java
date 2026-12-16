package dev.skillforge.app.audit.domain;

import java.time.OffsetDateTime;

/**
 * Entrée du journal d'audit admin (SF-101), telle que restituée en lecture. L'acteur est résolu
 * (email / nom d'affichage) par jointure ; {@code actorEmail} peut être nul si le compte n'existe
 * plus ou si l'action n'était pas authentifiée.
 */
public record AdminAuditEntry(
        OffsetDateTime createdAt,
        String actorEmail,
        String actorName,
        String method,
        String path,
        int status) {
}
