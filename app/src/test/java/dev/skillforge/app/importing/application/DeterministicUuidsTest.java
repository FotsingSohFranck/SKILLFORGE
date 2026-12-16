package dev.skillforge.app.importing.application;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Parité stricte des UUID v5 avec le pipeline Node ({@code ingest.mjs}). Les valeurs de référence
 * sont celles produites par {@code uuidv5()} de {@code content-pipeline/ingest.mjs} (même namespace,
 * même algorithme SHA-1). Toute divergence casserait le lien quiz ↔ section de contenu.
 */
class DeterministicUuidsTest {

    @Test
    void quizId_correspond_a_la_reference_js() {
        assertEquals(
                UUID.fromString("8f882f65-38e6-510d-90e1-0a8c5eff6cc4"),
                DeterministicUuids.quizId("docker", "building-images-cache-check"));
    }

    @Test
    void challengeId_correspond_a_la_reference_js() {
        assertEquals(
                UUID.fromString("2b7760ce-2176-52a5-bc40-88aaca065940"),
                DeterministicUuids.challengeId("docker", "building-images", "Titre"));
    }

    @Test
    void est_un_uuid_version_5() {
        UUID id = DeterministicUuids.quizId("docker", "building-images-cache-check");
        assertEquals(5, id.version());
        assertEquals(2, id.variant()); // variante RFC 4122 (IETF)
    }

    @Test
    void est_deterministe() {
        assertEquals(
                DeterministicUuids.quizId("rust", "ownership-basics"),
                DeterministicUuids.quizId("rust", "ownership-basics"));
    }
}
