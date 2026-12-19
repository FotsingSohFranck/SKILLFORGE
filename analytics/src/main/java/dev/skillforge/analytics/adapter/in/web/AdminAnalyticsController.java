package dev.skillforge.analytics.adapter.in.web;

import dev.skillforge.analytics.domain.model.AdminAnalytics.ExamAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.LearnerAnalytics;
import dev.skillforge.analytics.domain.model.AdminAnalytics.MostFailedQuestion;
import dev.skillforge.analytics.domain.model.AdminAnalytics.RoadmapAnalytics;
import dev.skillforge.analytics.domain.port.in.GetAdminAnalyticsUseCase;
import dev.skillforge.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Tableaux de bord analytiques admin (SF-100) : par parcours, par examen, par apprenant.
 * Réservé ADMIN (règle {@code /api/v1/admin/**}). Lecture seule.
 */
@RestController
@RequestMapping("/api/v1/admin/analytics")
public class AdminAnalyticsController {

    private final GetAdminAnalyticsUseCase analytics;

    public AdminAnalyticsController(GetAdminAnalyticsUseCase analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/roadmaps")
    public Mono<ApiResponse<List<RoadmapAnalytics>>> byRoadmap() {
        return analytics.byRoadmap().collectList().map(ApiResponse::ok);
    }

    @GetMapping("/exams")
    public Mono<ApiResponse<List<ExamAnalytics>>> byExam() {
        return analytics.byExam().collectList().map(ApiResponse::ok);
    }

    @GetMapping("/learners")
    public Mono<ApiResponse<List<LearnerAnalytics>>> byLearner() {
        return analytics.byLearner().collectList().map(ApiResponse::ok);
    }

    @GetMapping("/failed-questions")
    public Mono<ApiResponse<List<MostFailedQuestion>>> mostFailedQuestions() {
        return analytics.mostFailedQuestions().collectList().map(ApiResponse::ok);
    }
}
