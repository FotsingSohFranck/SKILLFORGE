package dev.skillforge.evaluation.domain.port.in;

import dev.skillforge.evaluation.domain.moderation.QuestionReportView;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Port entrant (admin) : file de modération des signalements de questions (SF-101c). */
public interface ModerateReportsUseCase {

    /** Liste les signalements, filtrés par statut si {@code status} est non vide. */
    Flux<QuestionReportView> list(String status);

    /** Change le statut d'un signalement (RESOLVED / DISMISSED) et renvoie la vue à jour. */
    Mono<QuestionReportView> updateStatus(UUID id, String status, UUID resolverId);
}
