package dev.skillforge.evaluation.domain.moderation;

/** Cycle de vie d'un signalement de question (SF-101c). */
public enum ReportStatus {
    /** En attente de traitement par un modérateur. */
    OPEN,
    /** Traité : le signalement était fondé (correction à prévoir). */
    RESOLVED,
    /** Rejeté : signalement non fondé. */
    DISMISSED;

    public static boolean isValid(String value) {
        if (value == null) {
            return false;
        }
        for (ReportStatus s : values()) {
            if (s.name().equals(value)) {
                return true;
            }
        }
        return false;
    }
}
