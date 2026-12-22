package dev.skillforge.evaluation.adapter.in.web;

import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.evaluation.adapter.in.web.dto.MasteryDtos;
import dev.skillforge.evaluation.adapter.in.web.mapper.MasteryWebMapper;
import dev.skillforge.evaluation.domain.port.in.AnswerMasteryUseCase;
import dev.skillforge.evaluation.domain.port.in.GetMasteryStateUseCase;
import dev.skillforge.evaluation.domain.port.in.StartMasteryUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.UUID;

/** Déroulé immersif de l'épreuve de maîtrise : démarrage, reprise, réponse question par question. */
@RestController
@RequestMapping("/api/v1/mastery")
public class MasteryController {

    private final StartMasteryUseCase start;
    private final GetMasteryStateUseCase state;
    private final AnswerMasteryUseCase answer;
    private final dev.skillforge.evaluation.domain.port.in.GetMasteryAvailabilityUseCase availability;

    public MasteryController(StartMasteryUseCase start, GetMasteryStateUseCase state, AnswerMasteryUseCase answer,
            dev.skillforge.evaluation.domain.port.in.GetMasteryAvailabilityUseCase availability) {
        this.start = start;
        this.state = state;
        this.answer = answer;
        this.availability = availability;
    }

    /** Indique si une banque de maîtrise existe pour le nœud (SF-95e : masquer le bouton sinon). */
    @GetMapping("/nodes/{nodeId}/availability")
    public Mono<ApiResponse<java.util.Map<String, Boolean>>> available(@PathVariable UUID nodeId) {
        return availability.isAvailable(nodeId).map(a -> ApiResponse.ok(java.util.Map.of("available", a)));
    }

    @PostMapping("/nodes/{nodeId}/attempts")
    public Mono<ResponseEntity<ApiResponse<MasteryDtos.SessionDto>>> start(
            Principal principal, @PathVariable UUID nodeId) {
        return start.start(learner(principal), nodeId)
                .map(MasteryWebMapper::toDto)
                .map(dto -> ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto)));
    }

    @GetMapping("/attempts/{attemptId}")
    public Mono<ApiResponse<MasteryDtos.SessionDto>> state(Principal principal, @PathVariable UUID attemptId) {
        return state.state(learner(principal), attemptId).map(MasteryWebMapper::toDto).map(ApiResponse::ok);
    }

    @PostMapping("/attempts/{attemptId}/answer")
    public Mono<ApiResponse<MasteryDtos.AnswerDto>> answer(
            Principal principal, @PathVariable UUID attemptId, @RequestBody MasteryDtos.AnswerRequest request) {
        return answer.answer(learner(principal), attemptId, request.chosen())
                .map(MasteryWebMapper::toDto)
                .map(ApiResponse::ok);
    }

    private static UUID learner(Principal principal) {
        return UUID.fromString(principal.getName());
    }
}
