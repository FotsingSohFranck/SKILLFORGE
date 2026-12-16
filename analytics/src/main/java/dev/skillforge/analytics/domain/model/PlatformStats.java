package dev.skillforge.analytics.domain.model;

/**
 * Agrégats globaux de la plateforme pour le tableau de bord d'administration (SF-97b).
 * Value object en lecture seule : des compteurs d'entités réparties sur plusieurs contextes
 * bornés, exposés au contexte {@code analytics} (lecture seule, cf. docs/ARCHITECTURE.md).
 *
 * @param users           nombre total de comptes utilisateurs
 * @param learners        comptes portant le rôle LEARNER
 * @param instructors     comptes portant le rôle INSTRUCTOR
 * @param admins          comptes portant le rôle ADMIN
 * @param roadmaps        parcours publiés
 * @param nodes           nœuds (compétences) tous parcours confondus
 * @param lessons         leçons
 * @param quizQuestions   questions de quiz
 * @param examQuestions   questions d'examens blancs
 * @param masteryBanks    banques d'épreuve de maîtrise (une par nœud couvert)
 * @param finalChallenges scénarios de Final Challenge
 */
public record PlatformStats(
        long users,
        long learners,
        long instructors,
        long admins,
        long roadmaps,
        long nodes,
        long lessons,
        long quizQuestions,
        long examQuestions,
        long masteryBanks,
        long finalChallenges) {
}
