package dev.skillforge.app.media.domain;

import dev.skillforge.common.error.BusinessRuleException;

import java.util.regex.Pattern;

/**
 * Clé logique d'une image configurable = son chemin servi, sans extension (ex. {@code tracks/docker},
 * {@code landing/hero-home}, {@code lessons/mon-slug}). Sert aussi de chemin de stockage sur disque :
 * la validation stricte (segments en minuscules, pas de {@code ..}) ferme toute traversée de chemin.
 */
public final class MediaKey {

    private static final Pattern VALID =
            Pattern.compile("^[a-z0-9][a-z0-9_-]*(/[a-z0-9][a-z0-9_-]*)*$");
    private static final int MAX_LENGTH = 200;

    private MediaKey() {
    }

    /** Normalise (retire les slashs de bord) et valide la clé, ou lève une exception métier (422). */
    public static String sanitize(String raw) {
        String key = raw == null ? "" : raw.strip();
        if (key.startsWith("/")) {
            key = key.substring(1);
        }
        if (key.endsWith("/")) {
            key = key.substring(0, key.length() - 1);
        }
        if (key.isEmpty() || key.length() > MAX_LENGTH || !VALID.matcher(key).matches()) {
            throw new BusinessRuleException("MEDIA_KEY_INVALID", "Clé d'image invalide : " + raw);
        }
        return key;
    }
}
