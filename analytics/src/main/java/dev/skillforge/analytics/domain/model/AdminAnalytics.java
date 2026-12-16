package dev.skillforge.analytics.domain.model;

/**
 * Projections de reporting pour les tableaux de bord admin (SF-100). Lecture seule, agrégats
 * uniquement (aucune donnée personnelle au-delà du nom d'affichage choisi par l'apprenant).
 */
public final class AdminAnalytics {

    private AdminAnalytics() {
    }

    /** Statistiques par parcours : inscriptions, progression moyenne, complétions, abandons. */
    public record RoadmapAnalytics(
            String slug,
            String title,
            boolean certification,
            long enrollments,
            double avgProgress,
            long completed,
            long dropouts) {
    }

    /** Statistiques par examen blanc : tentatives, réussites, taux de réussite, score moyen. */
    public record ExamAnalytics(
            String title,
            long attempts,
            long passed,
            double passRate,
            double avgScorePct) {
    }

    /** Statistiques par apprenant : parcours suivis, progression moyenne, maîtrises acquises. */
    public record LearnerAnalytics(
            String displayName,
            long enrollments,
            double avgProgress,
            long masteryPassed) {
    }
}
