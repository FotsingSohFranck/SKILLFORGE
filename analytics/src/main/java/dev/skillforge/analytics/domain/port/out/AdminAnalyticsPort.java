package dev.skillforge.analytics.domain.port.out;

import dev.skillforge.analytics.domain.model.AdminAnalytics.ExamAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.LearnerAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.MostFailedQuestion;
import dev.skillforge.analytics.domain.model.AdminAnalytics.RoadmapAnalytics;
import reactor.core.publisher.Flux;

/** Port de lecture des agrégats analytiques admin (SF-100). */
public interface AdminAnalyticsPort {

    Flux<RoadmapAnalytics> byRoadmap();

    Flux<ExamAnalytics> byExam();

    Flux<LearnerAnalytics> byLearner();

    Flux<MostFailedQuestion> mostFailedQuestions();
}
