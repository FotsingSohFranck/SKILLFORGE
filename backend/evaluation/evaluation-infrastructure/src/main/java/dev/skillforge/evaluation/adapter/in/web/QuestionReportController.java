package dev.skillforge.evaluation.adapter.in.web;

import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.evaluation.domain.port.in.ReportQuestionUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

/**
 * Signalement d'une question par un apprenant (SF-101c, côté apprenant). Authentifié (tout rôle) ;
 * le signaleur est le principal. Alimente la file de modération admin.
 */
@RestController
@RequestMapping("/api/v1/questions")
public class QuestionReportController {

    private final ReportQuestionUseCase report;

    public QuestionReportController(ReportQuestionUseCase report) {
        this.report = report;
    }

    @PostMapping("/{questionId}/reports")
    public Mono<ResponseEntity<ApiResponse<Map<String, UUID>>>> create(
            Principal principal, @PathVariable UUID questionId, @Valid @RequestBody ReportRequest body) {
        UUID reporter = UUID.fromString(principal.getName());
        return report.report(questionId, reporter, body.reason())
                .map(id -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(Map.of("id", id))));
    }

    public record ReportRequest(@NotBlank @Size(max = 2000) String reason) {
    }
}
