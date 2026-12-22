package dev.skillforge.analytics.application;

import dev.skillforge.analytics.domain.model.AdminAnalytics.ExamAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.LearnerAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.MostFailedQuestion;
import dev.skillforge.analytics.domain.model.AdminAnalytics.RoadmapAnalytics;
import dev.skillforge.analytics.domain.port.in.GetAdminAnalyticsUseCase;
import dev.skillforge.analytics.domain.port.out.AdminAnalyticsPort;
import reactor.core.publisher.Flux;

/** Tableaux de bord analytiques : délègue au port de lecture. */
public class AdminAnalyticsService implements GetAdminAnalyticsUseCase {

    private final AdminAnalyticsPort port;

    public AdminAnalyticsService(AdminAnalyticsPort port) {
        this.port = port;
    }

    @Override
    public Flux<RoadmapAnalytics> byRoadmap() {
        return port.byRoadmap();
    }

    @Override
    public Flux<ExamAnalytics> byExam() {
        return port.byExam();
    }

    @Override
    public Flux<LearnerAnalytics> byLearner() {
        return port.byLearner();
    }

    @Override
    public Flux<MostFailedQuestion> mostFailedQuestions() {
        return port.mostFailedQuestions();
    }
}
