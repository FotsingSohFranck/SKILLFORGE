package dev.skillforge.analytics.adapter.in.web.dto;

import dev.skillforge.analytics.domain.model.PlatformStats;

/** DTO web des agrégats globaux (tableau de bord admin, SF-97b). */
public record PlatformStatsResponse(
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

    public static PlatformStatsResponse from(PlatformStats s) {
        return new PlatformStatsResponse(
                s.users(), s.learners(), s.instructors(), s.admins(),
                s.roadmaps(), s.nodes(), s.lessons(),
                s.quizQuestions(), s.examQuestions(), s.masteryBanks(), s.finalChallenges());
    }
}
