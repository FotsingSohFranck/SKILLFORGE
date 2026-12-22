package dev.skillforge.app.importing.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * UUID v5 déterministes, strictement identiques à ceux du pipeline Node ({@code ingest.mjs}).
 * Garantit que l'id d'un quiz importé correspond au {@code quizId} injecté dans les sections de
 * contenu qui le référencent (upsert idempotent, parité avec l'ingestion CLI historique).
 *
 * <p>Algorithme : {@code SHA1(namespace ++ name)}, 16 premiers octets, version 5 + variante RFC 4122.
 */
final class DeterministicUuids {

    /** Même namespace que {@code ingest.mjs} (constante {@code NS}). */
    private static final byte[] NAMESPACE = bytesOf("5f6b2e10-0000-4000-8000-736b696c6c66");

    private DeterministicUuids() {
    }

    /** Id d'un quiz à partir du slug de parcours et de sa ref logique. */
    static UUID quizId(String slug, String ref) {
        return v5("quiz:" + slug + ":" + ref);
    }

    /** Id d'un défi de code (slug de parcours, slug de nœud, titre). */
    static UUID challengeId(String slug, String node, String title) {
        return v5("challenge:" + slug + ":" + node + ":" + title);
    }

    /** Id d'un examen blanc (slug de parcours, titre). */
    static UUID examId(String slug, String title) {
        return v5("exam:" + slug + ":" + title);
    }

    static UUID v5(String name) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update(NAMESPACE);
            sha1.update(name.getBytes(StandardCharsets.UTF_8));
            byte[] b = sha1.digest(); // 20 octets ; on ne garde que les 16 premiers
            b[6] = (byte) ((b[6] & 0x0f) | 0x50); // version 5
            b[8] = (byte) ((b[8] & 0x3f) | 0x80); // variante RFC 4122
            long msb = 0;
            long lsb = 0;
            for (int i = 0; i < 8; i++) {
                msb = (msb << 8) | (b[i] & 0xff);
            }
            for (int i = 8; i < 16; i++) {
                lsb = (lsb << 8) | (b[i] & 0xff);
            }
            return new UUID(msb, lsb);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 indisponible", e);
        }
    }

    private static byte[] bytesOf(String uuid) {
        String hex = uuid.replace("-", "");
        byte[] b = new byte[16];
        for (int i = 0; i < 16; i++) {
            b[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return b;
    }
}
