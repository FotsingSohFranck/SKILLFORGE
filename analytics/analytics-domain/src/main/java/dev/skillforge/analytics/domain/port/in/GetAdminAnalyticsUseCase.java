package dev.skillforge.analytics.domain.port.in;

import dev.skillforge.analytics.domain.model.AdminAnalytics.ExamAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.LearnerAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.MostFailedQuestion;
import dev.skillforge.analytics.domain.model.AdminAnalytics.RoadmapAnalytics;
import reactor.core.publisher.Flux;

/**
 * Tableaux de bord analytiques pour la supervision admin (SF-100) : par parcours, par examen,
 * par apprenant et questions les plus ratées. Lecture seule.
 */
public interface GetAdminAnalyticsUseCase {

    Flux<RoadmapAnalytics> byRoadmap();

    Flux<ExamAnalytics> byExam();

    Flux<LearnerAnalytics> byLearner();

    Flux<MostFailedQuestion> mostFailedQuestions();
}
