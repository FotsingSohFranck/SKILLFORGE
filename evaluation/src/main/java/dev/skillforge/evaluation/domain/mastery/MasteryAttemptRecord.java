package dev.skillforge.evaluation.domain.mastery;

import java.util.List;
import java.util.UUID;

/** Tentative persistée : identité, épreuve rattachée, apprenant, statut et journal des réponses. */
public record MasteryAttemptRecord(
        UUID id,
        UUID testId,
        UUID learnerId,
        MasteryStatus status,
        List<MasteryEvent> events) {

    public MasteryAttemptRecord {
        events = List.copyOf(events);
    }
}
