package dev.skillforge.evaluation.domain.mastery;

/**
 * Paramètres par défaut appliqués à l'ingestion d'une épreuve de maîtrise lorsque le document
 * pivot ne les précise pas (SF-101b). Valeurs métier pures, sans dépendance technique.
 *
 * <ul>
 *   <li>{@code masteryPerCompetency} : bonnes réponses à accumuler par palier et par compétence ;</li>
 *   <li>{@code remediationBurst} : questions de renfort injectées après une erreur (non notées) ;</li>
 *   <li>{@code maxWrongFactor} : plafond d'erreurs = {@code passTarget * maxWrongFactor}.</li>
 * </ul>
 */
public record MasteryDefaults(int masteryPerCompetency, int remediationBurst, int maxWrongFactor) {

    /** Valeurs historiques (ex-constantes de l'ingestion), utilisées en secours si la config manque. */
    public static final MasteryDefaults FALLBACK = new MasteryDefaults(3, 2, 3);

    public MasteryDefaults {
        if (masteryPerCompetency <= 0) {
            throw new IllegalArgumentException("masteryPerCompetency doit être > 0");
        }
        if (remediationBurst < 0) {
            throw new IllegalArgumentException("remediationBurst doit être >= 0");
        }
        if (maxWrongFactor <= 0) {
            throw new IllegalArgumentException("maxWrongFactor doit être > 0");
        }
    }
}
