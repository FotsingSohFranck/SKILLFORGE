package dev.skillforge.app.importing.domain;

import java.util.List;

/**
 * Rapport d'un import de parcours : une entrée par ressource traitée, plus les totaux.
 * L'opération d'import <em>réussit</em> (HTTP 200) même si certaines ressources ont échoué :
 * le détail est porté par {@code entries}.
 */
public record ImportReport(String slug, int imported, int failed, List<Entry> entries) {

    /** Résultat par ressource. {@code status} vaut {@code "ok"} ou {@code "error"}. */
    public record Entry(String type, String ref, String status, String message) {

        public static Entry ok(String type, String ref) {
            return new Entry(type, ref, "ok", null);
        }

        public static Entry error(String type, String ref, String message) {
            return new Entry(type, ref, "error", message);
        }

        public boolean isError() {
            return "error".equals(status);
        }
    }
}
